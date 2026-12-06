package edu.cs4273.notams.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class LocationIdentifierTest
{
	@Test
	void normalizesBeforeCallingApi()
	{
		assertEquals( new LocationIdentifier( "KOKC" ),
				new LocationIdentifier( " kokc " ) );
		assertEquals( "1A2", new LocationIdentifier( "1a2" ).locationValue() );
	}

	@ParameterizedTest
	@NullAndEmptySource
	@ValueSource(strings = {
			" ", "AB", "ABCDE", "ABCDEF", "K!KC", "K OKC", "OKC?x=1"
	})
	void invalidInputIsNotAnApiFailure( final String input )
	{
		assertThrows( IllegalArgumentException.class,
				() -> new LocationIdentifier( input ) );
	}

	@ParameterizedTest
	@ValueSource(strings = { "OKC", "KOKC", "DFW", "KDFW", "DCA", "KDCA",
			"1A2" })
	void continentalUsAirportsAreAccepted( final String input )
	{
		assertEquals( input, new LocationIdentifier( input ).locationValue() );
	}

	@ParameterizedTest
	@ValueSource(strings = { "PANC", "ANC", "PHNL", "HNL", "TJSJ", "SJU",
			"PWAK", "MMMY", "CYYZ", "ZZZZ" })
	void airportsOutsideContinentalUsAreRejected( final String input )
	{
		final IllegalArgumentException thrown = assertThrows(
				IllegalArgumentException.class,
				() -> new LocationIdentifier( input ) );
		assertTrue( thrown.getMessage().contains( "contiguous US." ) );
	}

	@ParameterizedTest
	@CsvSource({ "SDX,SEZ", "sdx,SEZ", "YUM,NYL", "MQT,SAW" })
	void iataCodesBecomeFaaIdentifiers( final String input,
			final String expected )
	{
		assertEquals( expected, new LocationIdentifier( input ).locationValue() );
	}

	@ParameterizedTest
	@ValueSource(strings = { "BTN", "GCD", "SEZ", "KSEZ" })
	void faaIdentifiersWinOverMatchingIataCodes( final String input )
	{
		assertEquals( input, new LocationIdentifier( input ).locationValue() );
	}

	@Test
	void everyIataMappingPointsToAnAcceptedAirport() throws IOException
	{
		try( InputStream stream = LocationIdentifierTest.class
				.getResourceAsStream( "/iata-to-faa.txt" ) ) {
			assertNotNull( stream );
			final List<String> mappings = new String( stream.readAllBytes(),
					StandardCharsets.UTF_8 ).lines()
					.filter( line -> !line.startsWith( "#" ) ).toList();
			assertFalse( mappings.isEmpty() );
			for( final String mapping : mappings ) {
				final String[] codes = mapping.split( " " );
				assertEquals( codes[1],
						new LocationIdentifier( codes[0] ).locationValue(),
						mapping );
			}
		}
	}

	@Test
	void unknownAirportCodeIncludesNearbySuggestions()
	{
		final IllegalArgumentException thrown = assertThrows(
				IllegalArgumentException.class,
				() -> new LocationIdentifier( "KOKX" ) );

		assertTrue( thrown.getMessage().contains( "not found" ) );
		assertTrue( thrown.getMessage().contains( "KOKC" ) );
	}

	@Test
	void invalidFormatExplainsExpectedAirportCodeFormat()
	{
		final IllegalArgumentException thrown = assertThrows(
				IllegalArgumentException.class,
				() -> new LocationIdentifier( "AB" ) );

		assertTrue( thrown.getMessage().contains( "airport code is invalid" ) );
		assertTrue( thrown.getMessage().contains(
				"3-4 character airport identifier" ) );
	}
}
