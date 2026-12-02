package edu.cs4273.notams.prioritization;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import edu.cs4273.notams.objects.Notam;

import static org.junit.jupiter.api.Assertions.*;

public class KeywordNotamPrioritizerTest
{
	private final KeywordNotamPrioritizer prioritizer =
			new KeywordNotamPrioritizer();

	@Test
	public void testFlightTypeChangesPriority()
	{
		final Notam visualProcedure =
				new Notam( "1", "VFP RWY 18 PROCEDURE", "KOKC", "", "" );
		final Notam obstruction =
				new Notam( "2", "OBST NEAR AIRPORT", "KOKC", "", "" );
		final Notam specialProcedure =
				new Notam( "3", "SPECIAL PROCEDURE", "KOKC", "", "" );
		final Notam sid =
				new Notam( "4", "SID PROCEDURE", "KOKC", "", "" );
		final Notam iap =
				new Notam( "5", "IAP PROCEDURE", "KOKC", "", "" );
		final KeywordNotamPrioritizer ifrPrioritizer =
				new KeywordNotamPrioritizer(
						KeywordNotamPrioritizer.FlightType.IFR );
		final KeywordNotamPrioritizer vfrPrioritizer =
				new KeywordNotamPrioritizer(
						KeywordNotamPrioritizer.FlightType.VFR );

		assertEquals( 2, ifrPrioritizer.getPriority( visualProcedure ) );
		assertEquals( 1, vfrPrioritizer.getPriority( visualProcedure ) );
		assertEquals( 2, ifrPrioritizer.getPriority( obstruction ) );
		assertEquals( 1, vfrPrioritizer.getPriority( obstruction ) );
		assertEquals( 1, ifrPrioritizer.getPriority( specialProcedure ) );
		assertEquals( 3, vfrPrioritizer.getPriority( specialProcedure ) );
		assertEquals( 1, ifrPrioritizer.getPriority( sid ) );
		assertEquals( 3, vfrPrioritizer.getPriority( sid ) );
		assertEquals( 1, ifrPrioritizer.getPriority( iap ) );
		assertEquals( 3, vfrPrioritizer.getPriority( iap ) );
	}

	@Test
	public void testSortByPriority()
	{
		final Notam taxiway =
				new Notam( "1", "TWY A CLSD", "KOKC", "", "" );
		final Notam navigation =
				new Notam( "2", "NAV ILS U/S", "KOKC", "", "" );
		final Notam runway =
				new Notam( "3", "RWY 18/36 CLSD", "KOKC", "", "" );

		final List<Notam> notams = new ArrayList<>();
		notams.add( taxiway );
		notams.add( navigation );
		notams.add( runway );

		final List<Notam> result = prioritizer.prioritize( notams );

		assertEquals( List.of( runway, navigation, taxiway ), result );
	}

	@Test
	public void testSamePriorityKeepsOriginalOrder()
	{
		final Notam first =
				new Notam( "1", "RWY 18 CLSD", "KOKC", "", "" );
		final Notam second =
				new Notam( "2", "AD CLSD", "KOKC", "", "" );
		final Notam taxiway =
				new Notam( "3", "TWY A CLSD", "KOKC", "", "" );

		final List<Notam> notams = new ArrayList<>();
		notams.add( taxiway );
		notams.add( first );
		notams.add( second );

		final List<Notam> result = prioritizer.prioritize( notams );

		assertEquals( List.of( first, second, taxiway ), result );
	}

	@Test
	public void testLowercaseKeywords()
	{
		final Notam taxiway =
				new Notam( "1", "twy a clsd", "KOKC", "", "" );
		final Notam runway =
				new Notam( "2", "rwy 18 clsd", "KOKC", "", "" );

		final List<Notam> notams = new ArrayList<>();
		notams.add( taxiway );
		notams.add( runway );

		final List<Notam> result = prioritizer.prioritize( notams );

		assertEquals( List.of( runway, taxiway ), result );
	}

	@Test
	public void testUnknownTextStaysInMiddle()
	{
		final Notam unknown =
				new Notam( "1", "UNRECOGNIZED NOTICE", "KOKC", "", "" );
		final Notam taxiway =
				new Notam( "2", "TWY A CLSD", "KOKC", "", "" );
		final Notam runway =
				new Notam( "3", "RWY 18 CLSD", "KOKC", "", "" );

		final List<Notam> notams = new ArrayList<>();
		notams.add( taxiway );
		notams.add( unknown );
		notams.add( runway );

		final List<Notam> result = prioritizer.prioritize( notams );

		assertEquals( List.of( runway, unknown, taxiway ), result );
	}

	@Test
	public void testFirstKeywordDeterminesPriority()
	{
		final Notam navigation =
				new Notam( "1", "NAV ILS RWY 18 U/S", "KOKC", "", "" );
		final Notam runway =
				new Notam( "2", "RWY 18 CLSD", "KOKC", "", "" );

		final List<Notam> notams = new ArrayList<>();
		notams.add( navigation );
		notams.add( runway );

		final List<Notam> result = prioritizer.prioritize( notams );

		// NAV should get priority 2 even though RWY appears later.
		assertEquals( List.of( runway, navigation ), result );
	}

	@Test
	public void testEmptyList()
	{
		final List<Notam> notams = new ArrayList<>();

		final List<Notam> result = prioritizer.prioritize( notams );

		assertTrue( result.isEmpty() );
	}

	@Test
	public void testNullList()
	{
		assertNull( prioritizer.prioritize( null ) );
	}

	@Test
	public void testMissingTextStaysInMiddle()
	{
		final Notam missingText =
				new Notam( "1", null, "KOKC", "", "" );
		final Notam taxiway =
				new Notam( "2", "TWY A CLSD", "KOKC", "", "" );
		final Notam runway =
				new Notam( "3", "RWY 18 CLSD", "KOKC", "", "" );

		final List<Notam> notams = new ArrayList<>();
		notams.add( taxiway );
		notams.add( missingText );
		notams.add( runway );

		final List<Notam> result = prioritizer.prioritize( notams );

		assertEquals( List.of( runway, missingText, taxiway ), result );
	}

	@Test
	public void testSortMixedNotams()
	{
		final List<Notam> notams = new ArrayList<>();

		notams.add( new Notam(
				"1", "TWY A CLSD", "KOKC", "", "" ) );
		notams.add( new Notam(
				"2", "NAV ILS RWY 18 U/S", "KOKC", "", "" ) );
		notams.add( new Notam(
				"3", "RWY 18/36 CLSD", "KOKC", "", "" ) );
		notams.add( new Notam(
				"4", "UNRECOGNIZED NOTICE", "KOKC", "", "" ) );
		notams.add( new Notam(
				"5", "APRON WIP", "KOKC", "", "" ) );

		final List<Notam> result = prioritizer.prioritize( notams );

		assertEquals( 5, result.size() );
		assertEquals( "3", result.get( 0 ).notamId() );
		assertEquals( "2", result.get( 1 ).notamId() );
		assertEquals( "4", result.get( 2 ).notamId() );
		assertEquals( "1", result.get( 3 ).notamId() );
		assertEquals( "5", result.get( 4 ).notamId() );
	}

	@Test
	public void testNightNavigationIsMoreImportant()
	{
		final Notam taxiway =
				new Notam( "1", "TWY A CLSD", "KOKC", "", "" );
		final Notam navigation =
				new Notam( "2", "NAV ILS U/S", "KOKC", "", "" );

		final List<Notam> result = prioritizer.prioritize(
				new ArrayList<>( List.of( taxiway, navigation ) ),
				Instant.parse( "2026-12-02T06:45:00Z" ) );

		assertEquals( "2", result.get( 0 ).notamId() );
		assertEquals( "1", result.get( 1 ).notamId() );
	}

	@Test
	public void testNightTaxiwayPriorityDiffersFromDay()
	{
		final Notam taxiway =
				new Notam( "1", "TWY A CLSD", "KOKC", "", "" );

		assertEquals( 3, prioritizer.getPriority(
				taxiway, Instant.parse( "2026-12-02T14:00:00Z" ) ) );
		assertEquals( 2, prioritizer.getPriority(
				taxiway, Instant.parse( "2026-12-02T06:45:00Z" ) ) );
	}

	@Test
	public void testDepartureTimeStringOverload()
	{
		final Notam obstacle =
				new Notam( "1", "OBST LIGHTS U/S", "KOKC", "", "" );

		assertEquals( 1, prioritizer.getPriority(
				obstacle, "2026-12-02T06:45:00Z" ) );
	}

	@Test
	public void testDepartureTimeStringRequiresUtcSuffix()
	{
		final Notam obstacle =
				new Notam( "1", "OBST LIGHTS U/S", "KOKC", "", "" );

		final IllegalArgumentException thrown = assertThrows(
				IllegalArgumentException.class,
				() -> prioritizer.getPriority( obstacle, "23:15" ) );

		assertEquals(
				"Departure time must use ISO-8601 UTC format, "
						+ "for example 2026-12-02T06:45:00Z",
				thrown.getMessage() );
	}

	@Test
	public void testNightWindowUsesUSLocalTimeZonesForUtcInstant()
	{
		assertTrue( KeywordNotamPrioritizer.isNightTime(
				Instant.parse( "2026-12-02T06:45:00Z" ) ) );
		assertFalse( KeywordNotamPrioritizer.isNightTime(
				Instant.parse( "2026-12-02T14:00:00Z" ) ) );
		assertTrue( KeywordNotamPrioritizer.isNightTime(
				Instant.parse( "2026-06-02T06:45:00Z" ) ) );
	}


}