package edu.cs4273.notams.output;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

import edu.cs4273.notams.objects.Notam;

/**
 * This class writes notams to text files
 */
public class FileOutput
{
	private final NotamOutput output;

	public FileOutput()
	{
		this( new NotamOutput( notam -> 0, false ) );
	}

	public FileOutput( final NotamOutput output )
	{
		if( output == null ) {
			throw new IllegalArgumentException( "output cannot be null" );
		}
		this.output = output;
	}

	// Responsible for writing notams to a file and creating necessary directories
	public Path write( final Path file, final List<Notam> notams )
			throws IOException
	{
		if( file == null ) {
			throw new IllegalArgumentException( "file cannot be null" );
		}

		// The parent directiry could not exist so it must be created before writing
		final Path absoluteFile = file.toAbsolutePath();
		final Path parent = absoluteFile.getParent();
		if( parent != null ) {
			Files.createDirectories( parent );
		}

		// The file will be created if it does not exist and added to the file if it does
		try {
			Files.writeString( absoluteFile,
					output.renderToString( notams ),
					StandardOpenOption.CREATE,
					StandardOpenOption.TRUNCATE_EXISTING,
					StandardOpenOption.WRITE );
		}
		// In case of an exception, throw the error that shows file path
		catch( final IOException e ) {
			throw new IOException(
					"Could not save NOTAM results to " + absoluteFile, e );
		}

		return absoluteFile;
	}

	// A timestamped report is created with departure and destination codes
	public Path save( final String departureCode,
					  final String destinationCode,
					  final List<Notam> notams ) throws IOException
	{
		final String timestamp = LocalDateTime.now().format(
				DateTimeFormatter.ofPattern( "yyyyMMdd-HHmmss-SSS" ) );
		final String fileName = departureCode.toLowerCase( Locale.ROOT )
				+ "-" + destinationCode.toLowerCase( Locale.ROOT )
				+ "-" + timestamp + ".txt";
		return write( Path.of( fileName ), notams );
	}
}
