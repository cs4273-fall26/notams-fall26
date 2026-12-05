package edu.cs4273.notams.output;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import edu.cs4273.notams.objects.Notam;

class FileOutputTest
{
	@TempDir
	Path tempDirectory;


	// Makes sure file output has correct formatting and no color codes
	@Test
	void writesFormattedNotamsWithoutColor() throws Exception
	{
		final Notam notam = new Notam( "1", "RWY 18 CLSD",
				"KOKC", "2026-11-10T12:00:00Z",
				"2026-11-10T18:00:00Z" );
		final Path file = tempDirectory.resolve( "report.txt" );

		final Path written = new FileOutput().write( file, List.of( notam ) );

		assertEquals( file.toAbsolutePath(), written );
		assertEquals(
				"!KOKC KOKC RWY 18 CLSD "
				+ "2026-11-10T12:00:00Z-2026-11-10T18:00:00Z"
				+ System.lineSeparator() + System.lineSeparator(),
				Files.readString( written ) );
	}

	// Checks that a timestamped report is created in currect directory
	@Test
	void savesTimestampedReportInTheCurrentDirectory() throws Exception
	{
		final Path previousDirectory = Path.of( "" ).toAbsolutePath();
		final Path written = new FileOutput().save(
				"KOKC", "KDFW", List.of() );

		assertTrue( written.getFileName().toString()
				.matches( "kokc-kdfw-\\d{8}-\\d{6}-\\d{3}\\.txt" ) );
		assertEquals( previousDirectory, written.getParent() );
		assertEquals( "", Files.readString( written ) );
		Files.deleteIfExists( written );
	}
}
