package edu.cs4273.notams.processing;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import edu.cs4273.notams.objects.Notam;

// Removes the records we do not want to show to the user.
public final class NotamFilter
{
	private static final Logger LOGGER = LoggerFactory.getLogger(
			NotamFilter.class );

	private NotamFilter()
	{
	}

	// Different NOTAMs can share locations and effective times.
	// Keep them unless their NMS IDs match.
	public static List<Notam> removeRepeatedIds( final List<Notam> notams )
	{
		final Set<String> seenIds = new HashSet<>();
		final Set<String> seenNotices = new HashSet<>();
		final List<Notam> uniqueNotams = new ArrayList<>();

		for( final Notam notam : notams ) {
			final String id = notam.notamId();

			// Keep notices without IDs; remove repeated IDs from overlapping searches.
			if( id == null || id.isBlank() || seenIds.add( id ) ) {
				if( seenNotices.add( noticeKey( notam ) ) ) {
					uniqueNotams.add( notam );
				}
			}
		}

		LOGGER.info( "Fetched {} records; removed {} repeated IDs",
				notams.size(), notams.size() - uniqueNotams.size() );

		return uniqueNotams;
	}

	// The FAA can return the same notice under two IDs, sometimes with the
	// airport code at the start of the text.
	private static String noticeKey( final Notam notam )
	{
		final String location = notam.location();
		final String ident = location.length() > 3
				? location.substring( location.length() - 3 )
				: location;
		String text = notam.notamText().trim().replaceAll( "\\s+", " " );

		// Some copies end with coded dates, such as 2611261306-2703151306EST.
		text = text.replaceAll( " \\d{10,12}-(\\d{10,12}E[SD]T|PERM)$", "" );

		if( text.startsWith( ident + " " ) ) {
			text = text.substring( ident.length() + 1 );
		}

		// Some copies start with a feature word the others do not have.
		text = text.replaceFirst( "^(IAP|ODP|NAV|OBST) ", "" );

		return location + "|" + notam.startTime() + "|" + notam.endTime()
				+ "|" + text;
	}

	public static void removeCancellations( final List<Notam> notams )
	{
		notams.removeIf( notam -> notam.isCancellation() );
	}
}