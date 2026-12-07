package edu.cs4273.notams.processing;

import java.util.List;

import org.junit.jupiter.api.Test;

import edu.cs4273.notams.objects.Notam;

import static org.junit.jupiter.api.Assertions.*;

public class NotamGrouperTest
{
	private static Notam notam( String text, String location )
	{
		return new Notam( "1", text, location, "", "" );
	}

	// Tests closed runways at the same airport are grouped
	@Test
	public void testClosedRunwaysAreGrouped()
	{
		Notam first = notam( "RWY 17L/35R CLSD", "KOKC" );
		Notam second = notam( "RWY 13/31 CLSD", "KOKC" );

		List<List<Notam>> groups = NotamGrouper.group( List.of( first, second ) );

		assertEquals( 1, groups.size() );
		assertEquals( 2, groups.get( 0 ).size() );
	}

	// Tests different airports are not grouped
	@Test
	public void testDifferentAirportsAreNotGrouped()
	{
		Notam okc = notam( "RWY 17L/35R CLSD", "KOKC" );
		Notam tul = notam( "RWY 18L/36R CLSD", "KTUL" );

		assertEquals( 2, NotamGrouper.group( List.of( okc, tul ) ).size() );
	}

	// Tests a runway and a taxiway are not grouped
	@Test
	public void testDifferentSubjectsAreNotGrouped()
	{
		Notam runway = notam( "RWY 17L/35R CLSD", "KOKC" );
		Notam taxiway = notam( "TWY A CLSD", "KOKC" );

		assertEquals( 2, NotamGrouper.group( List.of( runway, taxiway ) ).size() );
	}

	// Tests the group stays where the first NOTAM was
	@Test
	public void testGroupKeepsOrder()
	{
		Notam runway = notam( "RWY 17L/35R CLSD", "KOKC" );
		Notam other = notam( "AD AP BEACON NOT AVBL", "KOKC" );
		Notam secondRunway = notam( "RWY 13/31 CLSD", "KOKC" );

		List<List<Notam>> groups =
				NotamGrouper.group( List.of( runway, other, secondRunway ) );

		assertEquals( List.of( runway, secondRunway ), groups.get( 0 ) );
		assertEquals( List.of( other ), groups.get( 1 ) );
	}

	// Tests the label for a few NOTAMs
	@Test
	public void testGetLabel()
	{
		assertEquals( "RWY CLSD",
				NotamGrouper.getLabel( notam( "OKC RWY 17L/35R CLSD", "KOKC" ) ) );
		assertEquals( "NAV U/S",
				NotamGrouper.getLabel( notam( "NAV VOR U/S", "KOKC" ) ) );
		assertNull(
				NotamGrouper.getLabel( notam( "OBST CRANE 200FT AGL", "KOKC" ) ) );
	}
}
