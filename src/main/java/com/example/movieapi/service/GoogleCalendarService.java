package com.example.movieapi.service;

import com.example.movieapi.exception.GoogleCalendarException;
import com.example.movieapi.exception.InvalidGoogleUserException;
import com.google.api.client.googleapis.json.GoogleJsonResponseException;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.JsonFactory;
import com.google.api.client.json.gson.GsonFactory;
import com.google.api.client.util.DateTime;
import com.google.api.services.calendar.Calendar;
import com.google.api.services.calendar.model.Event;
import com.google.api.services.calendar.model.EventDateTime;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.oauth2.client.OAuth2AuthorizeRequest;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

@Service
@Slf4j
public class GoogleCalendarService {

    private final OAuth2AuthorizedClientManager authorizedClientManager;

    public GoogleCalendarService(OAuth2AuthorizedClientManager authorizedClientManager) {
        this.authorizedClientManager = authorizedClientManager;
    }

    public void createMovieReleasedEvent(String googleSubject, String movieTitle) {
        if (googleSubject == null || googleSubject.isBlank()) {
            throw new InvalidGoogleUserException("Google user does not have a valid provider ID");
        }

        OAuth2AuthorizeRequest authorizeRequest = OAuth2AuthorizeRequest
                .withClientRegistrationId("google")
                .principal(googleSubject)
                .build();

        OAuth2AuthorizedClient authorizedClient = authorizedClientManager.authorize(authorizeRequest);
        if (authorizedClient == null) {
            throw new GoogleCalendarException(
                    "Unable to obtain Google authorization for google subject: " + googleSubject
            );
        }

        String accessToken = authorizedClient.getAccessToken().getTokenValue();

        try {
            NetHttpTransport httpTransport = new NetHttpTransport();
            JsonFactory jsonFactory = GsonFactory.getDefaultInstance();

            Calendar calendarService = new Calendar.Builder(
                    httpTransport, jsonFactory, httpRequest -> httpRequest
                    .getHeaders()
                    .setAuthorization("Bearer " + accessToken)
            ).setApplicationName("KinoW").build();

            Event.Creator creator = new Event.Creator();
            creator.setDisplayName("KinoW");

            Event event = new Event()
                    .setSummary("Movie " + movieTitle + " is out for streaming.")
                    .setDescription(movieTitle + " is now available for streaming and renting.")
                    .setCreator(creator);


            LocalDate startDate = LocalDate.now();
            DateTime start = new DateTime(startDate.format(DateTimeFormatter.ISO_LOCAL_DATE));
            event.setStart(new EventDateTime().setDate(start));

            LocalDate exclusiveEndDate = startDate.plusDays(1);
            DateTime end = new DateTime(exclusiveEndDate.format(DateTimeFormatter.ISO_LOCAL_DATE));
            event.setEnd(new EventDateTime().setDate(end));

            String calendarId = "primary";
            calendarService.events().insert(calendarId, event).execute();

        } catch (GoogleJsonResponseException e) {
            throw new GoogleCalendarException("Google Calendar API error", e);
        } catch (IOException e) {
            throw new GoogleCalendarException("Failed to create Google Calendar event", e);
        }
    }
}
