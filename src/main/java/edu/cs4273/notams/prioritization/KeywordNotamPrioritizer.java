package edu.cs4273.notams.prioritization;

import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import edu.cs4273.notams.objects.Notam;

public class KeywordNotamPrioritizer implements NotamPrioritizer
{
	public enum FlightType
	{
		IFR,
		VFR;

		public static FlightType fromArgument( final String value )
		{
			if( value == null || value.isBlank() ) {
				return IFR;
			}
			try {
				return valueOf( value.trim().toUpperCase( Locale.ROOT ) );
			}
			catch( final IllegalArgumentException e ) {
				throw new IllegalArgumentException(
						"Flight type must be IFR or VFR", e );
			}
		}
	}

	private static final Logger LOGGER = LoggerFactory.getLogger(
			KeywordNotamPrioritizer.class );
	private static final int NO_KEYWORD = -1;
	private static final LocalTime NIGHT_START = LocalTime.of( 18, 0 );
	private static final LocalTime NIGHT_END = LocalTime.of( 6, 0 );
	private static final List<ZoneId> CONTIGUOUS_US_ZONES = List.of(
			ZoneId.of( "America/New_York" ), // Eastern
			ZoneId.of( "America/Chicago" ), // Central
			ZoneId.of( "America/Denver" ), // Mountain
			ZoneId.of( "America/Phoenix" ), // Arizona (no DST)
			ZoneId.of( "America/Los_Angeles" ) ); // Pacific

	private final FlightType flightType;
	private final Instant departureTimeUtc;

	public KeywordNotamPrioritizer()
	{
		this( FlightType.IFR, (Instant) null );
	}

	public KeywordNotamPrioritizer( final FlightType flightType )
	{
		this( flightType, (Instant) null );
	}

	public KeywordNotamPrioritizer( final Instant departureTimeUtc )
	{
		this( FlightType.IFR, departureTimeUtc );
	}

	public KeywordNotamPrioritizer( final String departureTimeUtc )
	{
		this( FlightType.IFR, parseDepartureTimeUtc( departureTimeUtc ) );
	}

	public KeywordNotamPrioritizer( final FlightType flightType,
									final String departureTimeUtc )
	{
		this( flightType, parseDepartureTimeUtc( departureTimeUtc ) );
	}

	public KeywordNotamPrioritizer( final FlightType flightType,
									final Instant departureTimeUtc )
	{
		this.flightType = Objects.requireNonNull( flightType,
				"flightType must not be null" );
		this.departureTimeUtc = departureTimeUtc;
	}

	private static Instant parseDepartureTimeUtc(
			final String departureTimeUtc )
	{
		if( departureTimeUtc == null || departureTimeUtc.isBlank() ) {
			return null;
		}
		try {
			final String utcDateTime = departureTimeUtc.trim();
			if( !utcDateTime.endsWith( "Z" ) ) {
				throw new DateTimeParseException(
						"Expected a UTC date and time ending in Z",
						utcDateTime, 0 );
			}
			return Instant.parse( utcDateTime );
		}
		catch( final DateTimeParseException e ) {
			throw new IllegalArgumentException(
					"Departure time must use ISO-8601 UTC format, "
							+ "for example 2026-12-02T06:45:00Z",
					e );
		}
	}
	public int getPriority( final Notam notam )
	{
		return getPriority( notam, departureTimeUtc );
	}

	@Override
	public List<Notam> prioritize( final List<Notam> notams )
	{
		if( notams == null || notams.isEmpty() ) {
			return notams;
		}
		return prioritize( notams, departureTimeUtc );
	}

	public List<Notam> prioritize( final List<Notam> notams,
			final Instant departureTimeUtc )
	{
		if( notams == null || notams.isEmpty() ) {
			return notams;
		}

		final Map<Notam, Integer> priorities = new IdentityHashMap<>();
		for( final Notam notam : notams ) {
			int priority = keywordPriority( notam, flightType );
			if( priority == NO_KEYWORD ) {
				LOGGER.debug( "No priority keyword in NOTAM {}: {}",
						notam.notamId(), notam.notamText() );
				priority = 2;
			}
			priority = timeAdjustedPriority(
					notam, priority, departureTimeUtc );
			priorities.put( notam, priority );
		}

		notams.sort( Comparator.comparingInt( priorities::get ) );

		return notams;
	}

	public List<Notam> prioritize( final List<Notam> notams,
			final String departureTimeUtc )
	{
		return prioritize(
				notams, parseDepartureTimeUtc( departureTimeUtc ) );
	}

	public int getPriority( final Notam notam,
			final Instant departureTimeUtc )
	{
		final int priority = keywordPriority( notam, flightType );
		return timeAdjustedPriority(
				notam,
				priority == NO_KEYWORD ? 2 : priority,
				departureTimeUtc );
	}

	public int getPriority( final Notam notam,
			final String departureTimeUtc )
	{
		return getPriority(
				notam, parseDepartureTimeUtc( departureTimeUtc ) );
	}

	public static boolean isNightTime( final Instant timeUtc )
	{
		if( timeUtc == null ) {
			return false;
		}

		return CONTIGUOUS_US_ZONES.stream().anyMatch( zone ->
				isNightTime( timeUtc.atZone( zone ).toLocalTime() ) );
	}

	private static boolean isNightTime( final LocalTime localTime )
	{
		return !localTime.isBefore( NIGHT_START )
				|| localTime.isBefore( NIGHT_END );
	}

	// Nighttime priorities depend on visibility and navigation needs.
	private int timeAdjustedPriority( final Notam notam,
			final int basePriority, final Instant departureTimeUtc )
	{
		if( !isNightTime( departureTimeUtc ) || notam == null
				|| notam.notamText() == null ) {
			return basePriority;
		}

		final String text =
				notam.notamText().toUpperCase( Locale.ROOT );

		// Prioritize nighttime lighting, navigation, and obstacle information.
		if( text.contains( "LIGHT" ) || text.contains( "LGT" )
				|| text.contains( "OBST" ) || text.contains( "NAV" )
				|| text.contains( "ILS" ) || text.contains( "VOR" )
				|| text.contains( "NDB" ) ) {
			return Math.min( basePriority, 1 );
		}

		// Move ground operations back to standard priority at night.
		if( text.contains( "TWY" ) || text.contains( "APRON" ) ) {
			return 2;
		}

		return basePriority;
	}

	private int keywordPriority( final Notam notam, final FlightType type )
	{
		if( notam == null || notam.notamText() == null ) {
			return 2;
		}

		final String text =
				notam.notamText().toUpperCase( Locale.ROOT );

		final String[] words = text.split( "\\W+" );

		// Use the first subject keyword found in the text.
		for( final String word : words ) {
			final int priority = priorityForKeyword( word, type );
			if( priority != 0 ) {
				return priority;
			}
		}

		// Unknown notices stay in the middle for review.
		return NO_KEYWORD;
	}

	private static int priorityForKeyword( final String word,
										   final FlightType type )
	{
		if( word.equals( "AD" ) || word.equals( "RWY" )
				|| word.equals( "AIRSPACE" ) || word.equals( "SECURITY" ) ) {
			return 1;
		}

		if( type == FlightType.VFR
				&& ( word.equals( "VFP" ) || word.equals( "OBST" ) ) ) {
			return 1;
		}

		if( type == FlightType.IFR
				&& ( word.equals( "SPECIAL" ) || word.equals( "SID" )
						|| word.equals( "IAP" ) ) ) {
			return 1;
		}

		if( word.equals( "TWY" ) || word.equals( "APRON" )
				|| word.equals( "SVC" ) ) {
			return 3;
		}

		if( type == FlightType.IFR ) {
			if( word.equals( "NAV" ) || word.equals( "COM" )
					|| word.equals( "ODP" ) || word.equals( "STAR" )
					|| word.equals( "OBST" ) || word.equals( "CHART" )
					|| word.equals( "DATA" ) || word.equals( "DVA" )
					|| word.equals( "VFP" ) || word.equals( "ROUTE" ) ) {
				return 2;
			}
		}
		else if( word.equals( "NAV" ) || word.equals( "COM" )
				|| word.equals( "CHART" ) || word.equals( "DATA" )
				|| word.equals( "DVA" ) || word.equals( "ROUTE" ) ) {
			return 2;
		}
		else if( word.equals( "IAP" ) || word.equals( "ODP" )
				|| word.equals( "SID" ) || word.equals( "STAR" )
				|| word.equals( "SPECIAL" ) ) {
			return 3;
		}

		return 0;
	}

}