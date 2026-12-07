package edu.cs4273.notams.output;

import java.util.List;

import org.junit.jupiter.api.Test;

import edu.cs4273.notams.objects.Notam;
import edu.cs4273.notams.prioritization.KeywordNotamPrioritizer;

import static org.junit.jupiter.api.Assertions.*;

public class NotamOutputTest
{
	private final KeywordNotamPrioritizer prioritizer =
			new KeywordNotamPrioritizer();

	private static Notam notam( final String text )
	{
		return new Notam( "1", text, "KOKC", "2026-11-10T12:00:00Z",
				"2026-11-10T18:00:00Z" );
	}


	// Tests formatted line will use expected colors
	private void assertAllLinesColored( final String text, final String color )
	{
		final NotamOutput output =
				new NotamOutput( prioritizer::getPriority, true );

		final String line = output.formatLine( notam( text ) );

		assertTrue( line.startsWith( color ), line );
		assertTrue( line.endsWith( NotamColor.RESET ), line );
	}


	// Tests runway notams are red
	@Test
	public void testRunwayNotamIsRed()
	{
		assertAllLinesColored( "RWY 18/36 CLSD", NotamColor.RED );
	}

	// Tests navigation notams are orange
	@Test
	public void testNavigationNotamIsOrange()
	{
		assertAllLinesColored( "NAV ILS U/S", NotamColor.ORANGE );
	}

	// Tests unknown notams are orange
	@Test
	public void testUnknownNotamIsOrange()
	{
		assertAllLinesColored( "NOTHING KNOWN HERE", NotamColor.ORANGE );
	}

	// Tests taxiway notams are yellow
	@Test
	public void testTaxiwayNotamIsYellow()
	{
		assertAllLinesColored( "TWY A CLSD", NotamColor.YELLOW );
	}

	// Tests color off prints standard single line
	@Test
	public void testColorOffPrintsStandardSingleLine()
	{
		final NotamOutput output =
				new NotamOutput( prioritizer::getPriority, false );

		assertEquals(
				"!KOKC KOKC RWY 18 CLSD 2611101200-PERM",
				output.formatLine( notam( "RWY 18 CLSD" ) ) );
	}

	@Test
	public void testDefaultOutputPrintsPlainLines()
	{
		final String line =
				new NotamOutput().formatLine( notam( "RWY 18 CLSD" ) );

		assertEquals(
				"!KOKC KOKC RWY 18 CLSD 2611101200-PERM",
				line );
	}

	@Test
	public void testFormatsCompactValidityTime()
	{
		final Notam timedNotam = new Notam( "11/001", "RWY 18/36 CLSD",
				"OUN", "2611101200", "2611101800" );

		assertEquals(
				"!OUN OUN RWY 18/36 CLSD 2611101200-PERM",
				new NotamOutput( prioritizer::getPriority, false )
						.formatLine( timedNotam ) );
	}

	@Test
	public void testFormatsOffsetStartTimeAsUtc()
	{
		final Notam timedNotam = new Notam( "11/001", "RWY 18/36 CLSD",
				"OUN", "2026-11-10T14:00:00+02:00", "" );

		assertEquals(
				"!OUN OUN RWY 18/36 CLSD 2611101200-PERM",
				new NotamOutput( prioritizer::getPriority, false )
						.formatLine( timedNotam ) );
	}

	@Test
	public void testFlattensMultilineTextAndOmitsMissingValidity()
	{
		final Notam noTimeNotam = new Notam( "11/001",
				"RWY 18 CLSD\nDUE TO WORK", "OUN", "", "" );

		assertEquals( "!OUN OUN RWY 18 CLSD DUE TO WORK",
				new NotamOutput( prioritizer::getPriority, false )
						.formatLine( noTimeNotam ) );
	}

	// Tests similar NOTAMs are shown under one header
	@Test
	public void testSimilarNotamsShareOneMessage()
	{
		final Notam first = new Notam( "1", "RWY 17L/35R CLSD", "KOKC", "", "" );
		final Notam second = new Notam( "2", "RWY 13/31 CLSD", "KOKC", "", "" );
		final String nl = System.lineSeparator();

		assertEquals(
				"!KOKC KOKC RWY CLSD (2 NOTAMs)" + nl
						+ "  !KOKC KOKC RWY 17L/35R CLSD" + nl
						+ "  !KOKC KOKC RWY 13/31 CLSD",
				new NotamOutput( prioritizer::getPriority, false )
						.formatGroup( List.of( first, second ) ) );
	}
}