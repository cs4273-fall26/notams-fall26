package edu.cs4273.notams.input;

import java.io.IOException;

import org.apache.commons.cli.CommandLine;
import org.apache.commons.cli.CommandLineParser;
import org.apache.commons.cli.DefaultParser;
import org.apache.commons.cli.Option;
import org.apache.commons.cli.Options;
import org.apache.commons.cli.ParseException;
import org.apache.commons.cli.help.HelpFormatter;
import org.apache.commons.lang3.tuple.Triple;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class CliArgParser
{
	private static final Logger LOGGER = LoggerFactory.getLogger(
			CliArgParser.class );

	// ExitHandler solely exists for unit testing
	private static ExitHandler exitHandler = new ExitHandler();

	public static void setExitHandler( ExitHandler exitHandler )
	{
		CliArgParser.exitHandler = exitHandler;
	}

	public static void main( final String[] args )
	{
		parse( args );
	}

	public static class ExitHandler
	{
		public void exit( final int exitCode )
		{
			System.exit( exitCode );
		}
	}
	// Parses the departure time from the command line arguments.
	public static String parseDepartureTime( final String[] args )
	{
		if( args == null ) {
			return null;
		}
		for( int i = 0; i < args.length; i++ ) {
			if( "--departure-time".equals( args[i] )
					|| "-t".equals( args[i] ) ) {
				if( i + 1 < args.length ) {
					return args[i + 1];
				}
				throw new RuntimeException(
						new ParseException(
								"Missing value for --departure-time" ) );
			}
		}
		return null;
	}

	public static Triple<String, String, String> parse( String[] args )
	{
		// Options could be marked as "required" but this interferes with the
		// ability to provide the help option (providing only `--help` means
		// that it will complain that --departure and --destination weren't
		// provided). Required args are manually checked below after handling
		// the help case.
		final Options options = new Options();

		// @formatter:off
		final Option departureOption = Option.builder( "d" )
				.longOpt( "departure" )
				.hasArg()
				.desc( "Departure airport code" )
				.get();
		options.addOption( departureOption );

		// Short opt 'a' for 'arrival', it's not ideal but sidesteps clumsy
		// letter repetition ike -d and -D since 'departure' and 'destination'
		// both start with D
		final Option destinationOption = Option.builder( "a" )
				.longOpt( "destination" )
				.hasArg()
				.desc( "Destination airport code" )
				.get();
		options.addOption( destinationOption );

		final Option departureTimeOption = Option.builder( "t" )
				.longOpt( "departure-time" )
				.hasArg()
				.desc( "Departure date/time in UTC (ISO-8601, ex: "
						+ "2026-12-02T06:45:00Z)" )
				.get();
		options.addOption( departureTimeOption );
		final Option flightTypeOption = Option.builder( "f" )
				.longOpt( "flight-type" )
				.hasArg()
				.desc( "Flight type (ifr, vfr)" )
				.get();
		options.addOption( flightTypeOption );

		final Option helpOption = Option.builder( "h" )
				.longOpt( "help" )
				.desc( "Show help" )
				.get();
		options.addOption( helpOption );
		// @formatter:on

		final CommandLineParser commandLineParser = new DefaultParser();
		final CommandLine cmdLine;

		try {
			cmdLine = commandLineParser.parse( options, args );
		}
		catch( final ParseException e ) {
			LOGGER.error( "Unable to parse command line arguments", e );
			throw new RuntimeException( e );
		}

		if( cmdLine.hasOption( helpOption )
				|| cmdLine.getOptions().length == 0 ) {
			final HelpFormatter helpFormatter = HelpFormatter.builder().get();
			try {
				helpFormatter.printHelp( "CliArgParser",
						"CS4273 Group O Notam Prioritization System Options",
						options,
						"Please report any bugs to https://capstone-fall26.atlassian.net/jira/",
						true );
			}
			catch( final IOException e ) {
				// log and swallow exception, we're exiting anyway
				LOGGER.error( "Unable to print help", e );
				exitHandler.exit( 1 );
			}
			exitHandler.exit( 0 );
			return null;
		}

		final boolean deptProvided = cmdLine.hasOption( departureOption );
		final boolean destProvided = cmdLine.hasOption( destinationOption );

		if( !deptProvided || !destProvided ) {
			// @formatter:off
			throw new RuntimeException(new ParseException(
					"Missing required args: " +
							( !deptProvided ? "--departure <airport-code> " : "" )
							+ ( !destProvided ? "--destination <airport-code>" : "" ) ) );
			// @formatter:on
		}

		String departureCode = cmdLine.getOptionValue( departureOption );
		String destinationCode = cmdLine.getOptionValue( destinationOption );

		LOGGER.info( "Departure code: {}", departureCode );
		LOGGER.info( "Destination code: {}", destinationCode );
		String flightType = cmdLine.getOptionValue( flightTypeOption );
		LOGGER.info( "Flight type: {}", flightType );
		return Triple.of( departureCode, destinationCode, flightType );
	}
}
