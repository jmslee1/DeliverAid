/*
 * File: AddressLookup.java
 * Project: DeliverAid
 * Author: James Lee
 */
package deliveraid.app;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Finds the latitude and longitude of a Canadian street address with the
 * OpenStreetMap Nominatim search service, by reading the answer from a URL.
 * <p>
 * The service's usage policy (https://operations.osmfoundation.org/policies/nominatim/)
 * allows at most one request per second, asks every program to identify itself,
 * forbids automatic or bulk use, and requires that an app's use can be switched
 * off without a software update. So a lookup is made only when the dispatcher
 * clicks Look up, it sends a User-Agent naming the app, and the system property
 * {@value #URL_PROPERTY} can point it at another service or turn it off
 * ({@code -Ddeliveraid.geocoder=off}).
 *
 * @author James Lee
 */
public final class AddressLookup {

	/** Error code: the lookup failed or found nothing. */
	public static final int LOOKUP_FAILED = 6;

	/** Search address; the query goes on the end. One best match, in Canada only. */
	private static final String SEARCH = "https://nominatim.openstreetmap.org/search?format=jsonv2&limit=1&countrycodes=ca&q=";

	/** System property that replaces the search address, or turns lookups off with "off". */
	public static final String URL_PROPERTY = "deliveraid.geocoder";

	/** Identifies this program to the service, as its usage policy requires. */
	private static final String USER_AGENT = "DeliverAid/1.0 (courier dispatch console)";

	/** Longest wait to connect, and then for the answer, in milliseconds. */
	private static final int TIMEOUT_MS = 5000;

	/** Finds "lat":"45.4072" in the answer. */
	private static final Pattern LAT = Pattern.compile("\"lat\"\\s*:\\s*\"(-?\\d+(?:\\.\\d+)?)\"");

	/** Finds "lon":"-75.6880" in the answer. */
	private static final Pattern LON = Pattern.compile("\"lon\"\\s*:\\s*\"(-?\\d+(?:\\.\\d+)?)\"");

	private AddressLookup() {
	}

	/**
	 * Looks up an address. Waits on the network, so call it off the JavaFX
	 * thread.
	 *
	 * @param address the street address, ideally with the postal code
	 * @return {latitude, longitude}, or null if nothing matched
	 * @throws IOException if the service cannot be reached or answers with an
	 *                     error
	 */
	public static double[] find(String address) throws IOException {
		String search = System.getProperty(URL_PROPERTY, SEARCH);
		if ("off".equalsIgnoreCase(search)) {
			throw new IOException("Address lookup is switched off");
		}
		URL url = URI.create(search + URLEncoder.encode(address, StandardCharsets.UTF_8)).toURL();
		System.out.println("Address lookup: " + describe(url));
		HttpURLConnection http = (HttpURLConnection) url.openConnection();
		http.setRequestProperty("User-Agent", USER_AGENT);
		http.setConnectTimeout(TIMEOUT_MS);
		http.setReadTimeout(TIMEOUT_MS);
		try {
			int code = http.getResponseCode();
			if (code != HttpURLConnection.HTTP_OK) {
				throw new IOException("The address service answered HTTP " + code);
			}
			try (BufferedReader in = new BufferedReader(
					new InputStreamReader(http.getInputStream(), StandardCharsets.UTF_8))) {
				return parse(in.lines().collect(Collectors.joining()));
			}
		} finally {
			http.disconnect();
		}
	}

	/**
	 * Describes a URL by its parts, e.g. "protocol https, host
	 * nominatim.openstreetmap.org, port 443, file /search?...". A URL without a
	 * port uses its protocol's default port.
	 *
	 * @param url the URL
	 * @return the description
	 */
	public static String describe(URL url) {
		int port = url.getPort() == -1 ? url.getDefaultPort() : url.getPort();
		return "protocol " + url.getProtocol() + ", host " + url.getHost() + ", port " + port + ", file "
				+ url.getFile();
	}

	/**
	 * Reads the first match's coordinates from the service's JSON answer, e.g.
	 * {@code [{"lat":"45.4072","lon":"-75.6880", ...}]}.
	 *
	 * @param json the answer
	 * @return {latitude, longitude}, or null if the answer holds no match
	 */
	static double[] parse(String json) {
		Matcher lat = LAT.matcher(json);
		Matcher lon = LON.matcher(json);
		if (lat.find() && lon.find()) {
			return new double[] { Double.parseDouble(lat.group(1)), Double.parseDouble(lon.group(1)) };
		}
		return null;
	}
}
