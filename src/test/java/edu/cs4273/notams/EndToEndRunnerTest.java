package edu.cs4273.notams;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import edu.cs4273.notams.api.AirportCoordinateLookup;
import edu.cs4273.notams.api.LocationIdentifier;
import edu.cs4273.notams.api.NmsApiAccess;
import edu.cs4273.notams.api.NmsApiException;
import edu.cs4273.notams.api.RawNotamResponse;
import edu.cs4273.notams.objects.Notam;

class EndToEndRunnerTest
{
	@Test
	void processFetchesParsesAndPrioritizesRouteNotams()
			throws NmsApiException
	{
		final LocationIdentifier departure = new LocationIdentifier( "KOKC" );
		final LocationIdentifier destination = new LocationIdentifier( "KDEN" );

		final RawNotamResponse departureResponse = new RawNotamResponse(
				departure, """
                {
                  "data": {
                    "geojson": [
                      {
                        "properties": {
                          "coreNOTAMData": {
                            "notam": {
                              "id": "LONG",
                              "text": "RWY 18 CLOSED FOR MAINTENANCE",
                              "effectiveStart": "2026-10-19T10:00:00Z",
                              "effectiveEnd": "2026-10-20T10:00:00Z"
                            }
                          }
                        }
                      }
                    ]
                  }
                }
                """ );

		final RawNotamResponse destinationResponse = new RawNotamResponse(
				destination, """
                {
                  "data": {
                    "geojson": [
                      {
                        "properties": {
                          "coreNOTAMData": {
                            "notam": {
                              "id": "SHORT",
                              "text": "TWY A CLOSED"
                            }
                          }
                        }
                      }
                    ]
                  }
                }
                """ );

		// Return the taxiway first so the test checks that sorting moves the runway up.
		final RecordingApiClient apiClient = new RecordingApiClient(
				List.of( destinationResponse, departureResponse ) );

		final List<Notam> result = EndToEndRunner.process(
				departure, destination, apiClient );

		assertEquals( "KOKC", apiClient.startLocation.locationValue() );
		assertEquals( "KDEN", apiClient.endLocation.locationValue() );
		assertEquals( 2, result.size() );

		final Notam first = result.get( 0 );
		assertEquals( "LONG", first.notamId() );
		assertEquals( "KOKC", first.location() );
		assertEquals( "2026-10-19T10:00:00Z", first.startTime() );

		final Notam second = result.get( 1 );
		assertEquals( "SHORT", second.notamId() );
		assertEquals( "KDEN", second.location() );
	}

	@Test
	void processIncludesAreaNotamsAndRemovesRepeatedIds()
	{
		final LocationIdentifier departure = new LocationIdentifier( "ICT" );
		final LocationIdentifier destination = new LocationIdentifier( "OKC" );

		final String airportJson = """
                {
                  "data": {
                    "geojson": [
                      {
                        "properties": {
                          "coreNOTAMData": {
                            "notam": {
                              "id": "AIRPORT",
                              "text": "RWY CLSD",
                              "icaoLocation": "KICT"
                            }
                          }
                        }
                      }
                    ]
                  }
                }
                """;

		final String areaJson = """
                {
                  "data": {
                    "geojson": [
                      {
                        "properties": {
                          "coreNOTAMData": {
                            "notam": {
                              "id": "AIRPORT",
                              "text": "RWY CLSD",
                              "icaoLocation": "KICT"
                            }
                          }
                        }
                      },
                      {
                        "properties": {
                          "coreNOTAMData": {
                            "notam": {
                              "id": "NEARBY",
                              "text": "OBST TOWER LGT U/S",
                              "icaoLocation": "KAAO"
                            }
                          }
                        }
                      }
                    ]
                  }
                }
                """;

		final List<AirportCoordinateLookup.Coordinates> requestedPoints =
				new ArrayList<>();

		final NmsApiAccess apiClient = new NmsApiAccess()
		{
			@Override
			public List<RawNotamResponse> fetchNotamsForRoute(
					final LocationIdentifier start,
					final LocationIdentifier end )
			{
				return List.of( new RawNotamResponse( start, airportJson ) );
			}

			@Override
			public List<RawNotamResponse> fetchNotamsByLocation(
					final LocationIdentifier location )
			{
				return List.of();
			}

			@Override
			public String fetchNotamsByCode( final String code )
			{
				return "{\"data\":{}}";
			}

			@Override
			public String fetchNotamsByArea(
					final double latitude,
					final double longitude,
					final double radiusNauticalMiles )
			{
				assertEquals( 30.0, radiusNauticalMiles, 0.000005 );
				requestedPoints.add(
						new AirportCoordinateLookup.Coordinates(
								latitude, longitude ) );
				return areaJson;
			}
		};

		final List<Notam> result = EndToEndRunner.process(
				departure, destination, apiClient );

		assertEquals( 2, result.size() );
		assertEquals( "AIRPORT", result.get( 0 ).notamId() );
		assertEquals( "NEARBY", result.get( 1 ).notamId() );
		assertEquals( "KAAO", result.get( 1 ).location() );

		assertTrue( requestedPoints.size() > 2 );

		final AirportCoordinateLookup.Coordinates first = requestedPoints.get( 0 );
		assertEquals( 37.650314, first.latitude(), 0.000001 );
		assertEquals( -97.428583, first.longitude(), 0.000001 );

		final AirportCoordinateLookup.Coordinates last =
				requestedPoints.get( requestedPoints.size() - 1 );
		assertEquals( 35.393388, last.latitude(), 0.000001 );
		assertEquals( -97.598248, last.longitude(), 0.000001 );
	}

	@Test
	void processRemovesIcaoCopiesOfDomesticNotams() throws NmsApiException
	{
		final LocationIdentifier departure = new LocationIdentifier( "KHUT" );
		final LocationIdentifier destination = new LocationIdentifier( "KOKC" );

		// Shapes copied from the FAA staging response for HUT on 2026-12-02.
		final RawNotamResponse response = new RawNotamResponse(
				departure, """
                {
                  "data": {
                    "geojson": [
                      {
                        "properties": {
                          "coreNOTAMData": {
                            "notam": {
                              "id": "NMS_ID_DOMESTIC",
                              "number": "12/001",
                              "type": "N",
                              "classification": "DOM",
                              "location": "HUT",
                              "text": "NAV VOR U/S",
                              "effectiveStart": "2026-12-02T15:00:00Z",
                              "effectiveEnd": "2026-12-02T20:00:00Z"
                            }
                          }
                        }
                      },
                      {
                        "properties": {
                          "coreNOTAMData": {
                            "notam": {
                              "id": "NMS_ID_ICAO",
                              "number": "A0443/26",
                              "type": "N",
                              "classification": "INTL",
                              "icaoLocation": "KHUT",
                              "location": "KHUT",
                              "text": "HUT NAV VOR U/S",
                              "effectiveStart": "2026-12-02T15:00:00Z",
                              "effectiveEnd": "2026-12-02T20:00:00Z"
                            }
                          }
                        }
                      }
                    ]
                  }
                }
                """ );

		final List<Notam> result = EndToEndRunner.process( departure,
				destination, new RecordingApiClient( List.of( response ) ) );

		assertEquals( 1, result.size() );
		assertEquals( "NMS_ID_DOMESTIC", result.get( 0 ).notamId() );
	}

	private static final class RecordingApiClient implements NmsApiAccess
	{
		private final List<RawNotamResponse> responses;
		private LocationIdentifier startLocation;
		private LocationIdentifier endLocation;

		private RecordingApiClient( final List<RawNotamResponse> responses )
		{
			this.responses = responses;
		}

		@Override
		public List<RawNotamResponse> fetchNotamsForRoute(
				final LocationIdentifier startLocation,
				final LocationIdentifier endLocation )
				throws NmsApiException
		{
			this.startLocation = startLocation;
			this.endLocation = endLocation;
			return responses;
		}

		@Override
		public List<RawNotamResponse> fetchNotamsByLocation(
				final LocationIdentifier location )
				throws NmsApiException
		{
			return List.of();
		}

		@Override
		public String fetchNotamsByCode( final String code )
		{
			return "{\"data\":{}}";
		}

		@Override
		public String fetchNotamsByArea(
				final double latitude,
				final double longitude,
				final double radiusNauticalMiles )
				throws NmsApiException
		{
			return """
                    {
                      "data": {
                        "geojson": []
                      }
                    }
                    """;
		}
	}
}