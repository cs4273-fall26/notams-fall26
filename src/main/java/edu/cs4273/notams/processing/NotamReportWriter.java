package edu.cs4273.notams.processing;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import edu.cs4273.notams.objects.Notam;
import edu.cs4273.notams.output.FileOutput;
import edu.cs4273.notams.output.NotamOutput;

// Saves the NOTAM report to a timestamped .txt file.
public class NotamReportWriter
{
	private static final Logger LOGGER = LoggerFactory.getLogger(
			NotamReportWriter.class );

	private final FileOutput fileOutput;

	public NotamReportWriter( final NotamOutput fileOutput )
	{
		this.fileOutput = new FileOutput( fileOutput );
	}

	public Path save( final String departureCode,
					  final String destinationCode,
					  final List<Notam> notams ) throws IOException
	{
		final Path file = fileOutput.save(
				departureCode, destinationCode, notams );
		LOGGER.info( "Saved {} NOTAMs to {}",
				notams == null ? 0 : notams.size(), file );
		return file;
	}
}
