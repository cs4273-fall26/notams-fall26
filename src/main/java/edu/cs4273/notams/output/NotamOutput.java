package edu.cs4273.notams.output;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.function.ToIntFunction;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import edu.cs4273.notams.objects.Notam;
import edu.cs4273.notams.processing.NotamGrouper;

public class NotamOutput
{
	private static final DateTimeFormatter NOTAM_TIME_FORMAT =
			DateTimeFormatter.ofPattern( "yyMMddHHmm" )
					.withZone( ZoneOffset.UTC );

	private static final Logger LOGGER = LoggerFactory.getLogger(
			NotamOutput.class );

	private final ToIntFunction<Notam> priorityLookup;
	private final boolean useColor;

	public NotamOutput()
	{
		this( notam -> 0, false );
	}

	public NotamOutput( final ToIntFunction<Notam> priorityLookup )
	{
		this( priorityLookup, NotamColor.isEnabled( System.getenv( "NO_COLOR" ),
				System.console() != null ) );
	}

	public NotamOutput( final ToIntFunction<Notam> priorityLookup,
						final boolean useColor )
	{
		this.priorityLookup = priorityLookup;
		this.useColor = useColor;
	}

	public void render( List<Notam> notams )
	{
		// Checks if the NOTAMs are empty
		if( notams == null || notams.isEmpty() ) {
			LOGGER.info( "There are no NOTAMs available." );
			return;
		}

		for( List<Notam> group : NotamGrouper.group( notams ) ) {
			LOGGER.info( "{}", formatGroup( group ) );
		}
	}

	// Similar NOTAMs are shown as one message with a header line
	String formatGroup( final List<Notam> group )
	{
		if( group.size() == 1 ) {
			return formatLine( group.get( 0 ) );
		}

		final Notam first = group.get( 0 );
		final String location = first.location().trim();
		String header = "!" + location + " " + location + " "
				+ NotamGrouper.getLabel( first )
				+ " (" + group.size() + " NOTAMs)";
		if( useColor ) {
			header = NotamColor.apply( header,
					priorityLookup.applyAsInt( first ) );
		}

		String result = header;
		for( Notam n : group ) {
			result += System.lineSeparator() + "  " + formatLine( n );
		}
		return result;
	}

	// Formats a single notam as a one line string
	// Also, it optionally applies color based on priority
	String formatLine( final Notam n )
	{
		final String location = n.location().trim();
		final String text = n.notamText().trim().replaceAll( "\\s+", " " );
		final String startTime = n.startTime().trim();
		final String validity = startTime.isEmpty()
				? ""
				: formatStartTime( startTime ) + "-PERM";
		final String line = String.join( " ",
				"!" + location, location, text, validity ).trim();

		if( !useColor ) {
			return line;
		}

		// Priority determines the color applied to the line
		final int priority = priorityLookup.applyAsInt( n );
		return NotamColor.apply( line, priority );
	}

	private static String formatStartTime( final String startTime )
	{
		if( startTime.matches( "\\d{10}" ) ) {
			return startTime;
		}

		return NOTAM_TIME_FORMAT.format(
				OffsetDateTime.parse( startTime ).toInstant() );
	}


	public String renderToString( final List<Notam> notams )
	{
		final StringBuilder sb = new StringBuilder();
		if( notams == null || notams.isEmpty() ) {
			return sb.toString();
		}
		for( List<Notam> group : NotamGrouper.group( notams ) ) {
			sb.append( formatGroup( group ) ).append( System.lineSeparator() );
			sb.append( System.lineSeparator() );
		}
		return sb.toString();
	}
}