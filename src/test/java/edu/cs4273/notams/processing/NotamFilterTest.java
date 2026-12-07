package edu.cs4273.notams.processing;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import edu.cs4273.notams.objects.Notam;

class NotamFilterTest
{
	private static final String START = "2026-11-20T18:24:00Z";
	private static final String END = "2026-11-24T20:00:00Z";

	private static Notam notam( final String id, final String location,
								final String start, final String end,
								final String number,
								final String classification )
	{
		return new Notam( id, "RWY 19R ALS U/S", location, start, end, number,
				classification, "N" );
	}

	@Test
	void removesIcaoCopyThatHasDomesticTwin()
	{
		final Notam domestic = notam( "D", "KICT", START, END, "11/364", "DOM" );
		final Notam copy = notam( "I", "KICT", START, END, "A4155/26", "INTL" );
		final Notam other = notam( "X", "KOKC", START, END, "11/500", "DOM" );
		final List<Notam> notams = new ArrayList<>(
				List.of( domestic, copy, other ) );

		NotamFilter.removeIcaoCopies( notams );

		assertEquals( List.of( domestic, other ), notams );
	}

	@Test
	void removesIcaoCopyThatHasFdcTwin()
	{
		final Notam fdc = notam( "F", "KICT", START, END, "6/1272", "FDC" );
		final Notam copy = notam( "I", "KICT", START, END, "A2740/26", "INTL" );
		final List<Notam> notams = new ArrayList<>( List.of( copy, fdc ) );

		NotamFilter.removeIcaoCopies( notams );

		assertEquals( List.of( fdc ), notams );
	}

	@Test
	void matchesTwinWhenOnlyOneLocationHasKPrefix()
	{
		final Notam domestic = notam( "D", "HUT", START, END, "12/001", "DOM" );
		final Notam copy = notam( "I", "KHUT", START, END, "A0443/26", "INTL" );
		final List<Notam> notams = new ArrayList<>( List.of( domestic, copy ) );

		NotamFilter.removeIcaoCopies( notams );

		assertEquals( List.of( domestic ), notams );
	}

	@Test
	void keepsIcaoNotamWithoutTwin()
	{
		final Notam copy = notam( "I", "KZFW", START, END, "A0262/26", "INTL" );
		final List<Notam> notams = new ArrayList<>( List.of( copy ) );

		NotamFilter.removeIcaoCopies( notams );

		assertEquals( List.of( copy ), notams );
	}

	@Test
	void keepsIcaoNotamWhenTimesDiffer()
	{
		final Notam domestic = notam( "D", "KICT", START, END, "11/364", "DOM" );
		final Notam laterEnd = notam( "I", "KICT", START,
				"2026-11-25T20:00:00Z", "A4155/26", "INTL" );
		final List<Notam> notams = new ArrayList<>(
				List.of( domestic, laterEnd ) );

		NotamFilter.removeIcaoCopies( notams );

		assertEquals( List.of( domestic, laterEnd ), notams );
	}

	@Test
	void keepsIcaoNotamWhenLocationDiffers()
	{
		final Notam domestic = notam( "D", "KOKC", START, END, "11/364", "DOM" );
		final Notam copy = notam( "I", "KICT", START, END, "A4155/26", "INTL" );
		final List<Notam> notams = new ArrayList<>( List.of( domestic, copy ) );

		NotamFilter.removeIcaoCopies( notams );

		assertEquals( List.of( domestic, copy ), notams );
	}

	@Test
	void keepsDomesticNotamsThatShareTextAndTimes()
	{
		final Notam first = notam( "D1", "KICT", START, END, "11/364", "DOM" );
		final Notam second = notam( "D2", "KICT", START, END, "11/365", "DOM" );
		final List<Notam> notams = new ArrayList<>( List.of( first, second ) );

		NotamFilter.removeIcaoCopies( notams );

		assertEquals( List.of( first, second ), notams );
	}
}
