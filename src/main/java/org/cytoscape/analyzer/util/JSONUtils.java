package org.cytoscape.analyzer.util;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 *  Some useful JSON utils
 *
 */
public class JSONUtils  {
	private static final Pattern ESCAPED = Pattern.compile("\\\\([\"\\\\]|u00[01][0-9a-f])");

	//-----------------------------------------------
	public static Map<String, Object> jsonToMap(String json) {
		String[] lines = json.split("\n");
		Map<String, Object> map = new HashMap<>();
		
		for (String line : lines)
		{
			if (line.trim().length() == 0) continue;
			String[] tokens = line.split(":");
			if (tokens.length < 2) continue;
			String key = clean(tokens[0]);
			Object val = clean(tokens[1]);
			String s = val.toString();
			if (isDouble(s) && !isInteger(s))
				val = Double.parseDouble(val.toString());
				
			map.put(key,val);
		}
		return map;
	}
	
	private static String clean(String in) {
		String trimmed = in.trim();
		if (trimmed.charAt(0) == '"')
			trimmed = trimmed.substring(1);
		if (trimmed.endsWith(","))
			trimmed = trimmed.substring(0, trimmed.length()-1);
		if (trimmed.endsWith("\""))
			trimmed = trimmed.substring(0, trimmed.length()-1);
		return unescape(trimmed);
	}

	/** Escapes the characters that are not allowed inside a JSON string. */
	static String escape(String in) {
		StringBuilder out = new StringBuilder();
		for (char c : in.toCharArray()) {
			if (c == '"' || c == '\\')
				out.append('\\').append(c);
			else if (c < 0x20)
				out.append(String.format("\\u%04x", (int) c));
			else
				out.append(c);
		}
		return out.toString();
	}

	/** Reverts escape(). Any other backslash is kept, because older sessions have unescaped titles. */
	private static String unescape(String in) {
		return ESCAPED.matcher(in).replaceAll(m -> {
			String s = m.group(1);
			char c = s.length() == 1 ? s.charAt(0) : (char) Integer.parseInt(s.substring(1), 16);
			return Matcher.quoteReplacement(String.valueOf(c));
		});
	}

	private static boolean isDouble( String input ) {
	    try {
	    	Double.parseDouble( input );	        return true;
	    }
	    catch( NumberFormatException e ) {	        return false;	    }
	}
	
	private static boolean isInteger( String input ) {
	    try {
	    	Integer.parseInt( input );	        return true;
	    }
	    catch( NumberFormatException e ) {      return false;    }
	}
}
