import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * Builds src/main/resources/iata-to-faa.txt, which maps airline (IATA) codes
 * to the FAA or ICAO code that continental-us-airports.txt accepts. It only
 * lists IATA codes that the airport list doesn't already accept, so an FAA
 * code always keeps its FAA meaning.
 * <p>
 * Download airports.csv from a pinned commit of OurAirports' data repo:
 * https://github.com/davidmegginson/ourairports-data
 * The current map came from commit e92760ca151bf36fc4db60a3083917f4749e3dbb
 * (2026-12-06):
 * https://raw.githubusercontent.com/davidmegginson/ourairports-data/e92760ca151bf36fc4db60a3083917f4749e3dbb/airports.csv
 * <p>
 * Usage: java scripts/GenerateIataToFaa.java <airports.csv>
 * <continental-us-airports.txt> <commit> <commit-date> <output.txt>
 */
public class GenerateIataToFaa
{
	private static final Set<String> STATES = Set.of( "AL", "AR", "AZ", "CA",
			"CO", "CT", "DC", "DE", "FL", "GA", "IA", "ID", "IL", "IN", "KS",
			"KY", "LA", "MA", "MD", "ME", "MI", "MN", "MO", "MS", "MT", "NC",
			"ND", "NE", "NH", "NJ", "NM", "NV", "NY", "OH", "OK", "OR", "PA",
			"RI", "SC", "SD", "TN", "TX", "UT", "VA", "VT", "WA", "WI", "WV",
			"WY" );
	private static final String SOURCE_REPO = "https://github.com/davidmegginson/ourairports-data";

	public static void main( final String[] args ) throws IOException
	{
		if( args.length != 5 ) {
			System.err.println(
					"Usage: java scripts/GenerateIataToFaa.java <airports.csv> <continental-us-airports.txt> <commit> <commit-date> <output.txt>" );
			System.exit( 1 );
		}

		final Set<String> accepted = Files.readAllLines( Path.of( args[1] ) )
				.stream().filter( line -> !line.startsWith( "#" ) )
				.collect( Collectors.toSet() );

		final List<List<String>> rows = parseCsv( new String(
				Files.readAllBytes( Path.of( args[0] ) ),
				StandardCharsets.UTF_8 ).replace( "﻿", "" ) );
		final List<String> header = rows.get( 0 );
		final int country = header.indexOf( "iso_country" );
		final int region = header.indexOf( "iso_region" );
		final int iataCode = header.indexOf( "iata_code" );
		// The FAA code comes first, so the map points at it when it can.
		final int[] codeColumns = { header.indexOf( "local_code" ),
				header.indexOf( "icao_code" ), header.indexOf( "gps_code" ),
				header.indexOf( "ident" ) };

		final Map<String, String> mappings = new TreeMap<>();
		for( final List<String> row : rows.subList( 1, rows.size() ) ) {
			final String iata = row.get( iataCode ).trim();
			if( !row.get( country ).equals( "US" )
					|| !STATES.contains( row.get( region ).replace( "US-", "" ) )
					|| iata.isEmpty() || accepted.contains( iata ) ) {
				continue;
			}
			for( final int column : codeColumns ) {
				final String code = row.get( column ).trim();
				if( accepted.contains( code ) ) {
					mappings.put( iata, code );
					break;
				}
			}
		}

		final StringBuilder output = new StringBuilder();
		output.append(
				"# Airline (IATA) codes for the 48 contiguous states and DC, mapped to the\n" );
		output.append(
				"# code continental-us-airports.txt accepts. Format: IATA FAA\n" );
		output.append( "# Source: OurAirports airports.csv, commit " )
				.append( args[2] ).append( " (" ).append( args[3] )
				.append( ").\n" );
		output.append( "# " ).append( SOURCE_REPO ).append( "\n" );
		mappings.forEach( ( iata, code ) -> output.append( iata ).append( ' ' )
				.append( code ).append( "\n" ) );
		Files.writeString( Path.of( args[4] ), output.toString() );

		System.out.println(
				"Wrote " + mappings.size() + " IATA codes to " + args[4] );
	}

	// Splits CSV text into rows. A quoted field may hold commas, quotes or
	// line breaks.
	private static List<List<String>> parseCsv( final String text )
	{
		final List<List<String>> rows = new ArrayList<>();
		List<String> row = new ArrayList<>();
		final StringBuilder field = new StringBuilder();
		boolean quoted = false;
		for( int i = 0; i < text.length(); i++ ) {
			final char c = text.charAt( i );
			if( c == '"' && quoted && i + 1 < text.length()
					&& text.charAt( i + 1 ) == '"' ) {
				field.append( '"' );
				i++;
			}
			else if( c == '"' ) {
				quoted = !quoted;
			}
			else if( c == ',' && !quoted ) {
				row.add( field.toString() );
				field.setLength( 0 );
			}
			else if( ( c == '\n' || c == '\r' ) && !quoted ) {
				if( c == '\r' && i + 1 < text.length()
						&& text.charAt( i + 1 ) == '\n' ) {
					i++;
				}
				row.add( field.toString() );
				field.setLength( 0 );
				rows.add( row );
				row = new ArrayList<>();
			}
			else {
				field.append( c );
			}
		}
		if( field.length() > 0 || !row.isEmpty() ) {
			row.add( field.toString() );
			rows.add( row );
		}
		return rows;
	}
}
