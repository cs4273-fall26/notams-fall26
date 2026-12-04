package edu.cs4273.notams.api;

import java.util.List;

public interface NmsApiAccess
{

	List<RawNotamResponse> fetchNotamsForRoute(
			// Fetch NOTAMs for a specific route
			LocationIdentifier startLocation,
			LocationIdentifier endLocation )
			throws NmsApiException;

	List<RawNotamResponse> fetchNotamsByLocation(
			// Fetch NOTAMs by a specific location
			LocationIdentifier location )
			throws NmsApiException;

	// Fetch NOTAMs for a nationwide code, such as KFDC.
	String fetchNotamsByCode( String code )
			throws NmsApiException;

	// Fetch NOTAMs around coordinates; radius is in nautical miles.
	String fetchNotamsByArea(
			double latitude,
			double longitude,
			double radiusNauticalMiles )
			throws NmsApiException;
}
