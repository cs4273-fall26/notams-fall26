package edu.cs4273.notams.processing;

import java.util.ArrayList;
import java.util.List;

import edu.cs4273.notams.objects.Notam;

// Groups similar NOTAMs together so they show up as one message.
// For example, all the closed runways at one airport.
public class NotamGrouper
{
	private static final String[] SUBJECTS = { "RWY", "TWY", "APRON", "NAV",
			"COM", "SVC", "OBST" };

	public static List<List<Notam>> group( List<Notam> notams )
	{
		List<List<Notam>> groups = new ArrayList<>();

		for( Notam notam : notams ) {
			String label = getLabel( notam );
			boolean added = false;

			// Look for a group at the same airport with the same label
			if( label != null ) {
				for( List<Notam> group : groups ) {
					Notam first = group.get( 0 );
					if( first.location().equals( notam.location() )
							&& label.equals( getLabel( first ) ) ) {
						group.add( notam );
						added = true;
						break;
					}
				}
			}

			// Otherwise it gets its own group
			if( !added ) {
				List<Notam> newGroup = new ArrayList<>();
				newGroup.add( notam );
				groups.add( newGroup );
			}
		}

		return groups;
	}

	// Returns something like "RWY CLSD", or null if we don't group it
	public static String getLabel( Notam notam )
	{
		if( notam.notamText() == null ) {
			return null;
		}

		String text = notam.notamText().toUpperCase();
		String[] words = text.trim().split( "\\s+" );

		// Check the first two words since some NOTAMs start with the airport code
		String subject = null;
		for( int i = 0; i < words.length && i < 2; i++ ) {
			for( String s : SUBJECTS ) {
				if( words[i].equals( s ) ) {
					subject = s;
				}
			}
			if( subject != null ) {
				break;
			}
		}

		String condition = null;
		if( text.contains( "CLSD" ) || text.contains( "CLOSED" ) ) {
			condition = "CLSD";
		}
		else if( text.contains( "U/S" ) || text.contains( "UNSERVICEABLE" ) ) {
			condition = "U/S";
		}

		if( subject == null || condition == null ) {
			return null;
		}
		return subject + " " + condition;
	}
}
