package app.web;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Writes maps, lists, strings, numbers, booleans and null as JSON
 */
class Json {

	private Json() {
	}

	/**
	 * Map from alternating keys and values, in the given order
	 */
	static Map<String, Object> object(Object... keysAndValues) {
		Map<String, Object> map = new LinkedHashMap<String, Object>();
		for (int i = 0; i < keysAndValues.length; i += 2) {
			map.put((String) keysAndValues[i], keysAndValues[i + 1]);
		}
		return map;
	}

	static String write(Object value) {
		StringBuilder out = new StringBuilder();
		write(value, out);
		return out.toString();
	}

	private static void write(Object value, StringBuilder out) {
		if (value == null || value instanceof Number || value instanceof Boolean) {
			out.append(value);
		}
		else if (value instanceof Map) {
			out.append('{');
			for (Iterator<?> it = ((Map<?, ?>) value).entrySet().iterator(); it.hasNext();) {
				Map.Entry<?, ?> entry = (Map.Entry<?, ?>) it.next();
				writeString(entry.getKey().toString(), out);
				out.append(':');
				write(entry.getValue(), out);
				if (it.hasNext()) {
					out.append(',');
				}
			}
			out.append('}');
		}
		else if (value instanceof Iterable) {
			out.append('[');
			for (Iterator<?> it = ((Iterable<?>) value).iterator(); it.hasNext();) {
				write(it.next(), out);
				if (it.hasNext()) {
					out.append(',');
				}
			}
			out.append(']');
		}
		else {
			writeString(value.toString(), out);
		}
	}

	private static void writeString(String text, StringBuilder out) {
		out.append('"');
		for (int i = 0; i < text.length(); i++) {
			char c = text.charAt(i);
			if (c == '"' || c == '\\') {
				out.append('\\').append(c);
			}
			else if (c < 0x20 || c > 0x7e) {
				out.append(String.format("\\u%04x", (int) c));
			}
			else {
				out.append(c);
			}
		}
		out.append('"');
	}
}
