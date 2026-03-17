package com.resumeanalyzer.service;

import okhttp3.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.test.util.ReflectionTestUtils;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class GrokApiServiceTest {

    private GrokApiService grokApiService;

    @Mock
    private OkHttpClient client;

    @Mock
    private FileStorageService fileStorageService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        // By default: no stored key, fall back to the injected property key
        when(fileStorageService.getApiKey()).thenReturn(null);
        grokApiService = new GrokApiService(fileStorageService);
        ReflectionTestUtils.setField(grokApiService, "apiKey", "test-key");
        ReflectionTestUtils.setField(grokApiService, "apiUrl", "http://test-url");
        ReflectionTestUtils.setField(grokApiService, "modelName", "test-model");
        ReflectionTestUtils.setField(grokApiService, "client", client);
    }

    // ── Happy-path tests ──────────────────────────────────────────────────────

    @Test
    void testCallGrok_success() throws IOException {
        String mockResponseJson = "{\"choices\":[{\"message\":{\"content\":\"{\\\"ats_score\\\": 85}\"}}]}";

        Call mockCall = mock(Call.class);
        Response mockResponse = new Response.Builder()
                .request(new Request.Builder().url("http://test-url").build())
                .protocol(Protocol.HTTP_1_1)
                .code(200)
                .message("OK")
                .body(ResponseBody.create(mockResponseJson, MediaType.get("application/json")))
                .build();

        when(client.newCall(any())).thenReturn(mockCall);
        when(mockCall.execute()).thenReturn(mockResponse);

        String result = grokApiService.callGrok("Prompt");
        assertEquals("{\"ats_score\": 85}", result);
    }

    @Test
    void testCallGrok_stripsMarkdownFences() throws IOException {
        String mockResponseJson = "{\"choices\":[{\"message\":{\"content\":\"```json\\n{\\\"ats_score\\\": 90}\\n```\"}}]}";

        Call mockCall = mock(Call.class);
        Response mockResponse = new Response.Builder()
                .request(new Request.Builder().url("http://test-url").build())
                .protocol(Protocol.HTTP_1_1)
                .code(200)
                .message("OK")
                .body(ResponseBody.create(mockResponseJson, MediaType.get("application/json")))
                .build();

        when(client.newCall(any())).thenReturn(mockCall);
        when(mockCall.execute()).thenReturn(mockResponse);

        String result = grokApiService.callGrok("Prompt");
        assertEquals("{\"ats_score\": 90}", result);
    }

    // ── Error / auth tests ────────────────────────────────────────────────────

    @Test
    void testCallGrok_apiError() throws IOException {
        Call mockCall = mock(Call.class);
        Response mockResponse = new Response.Builder()
                .request(new Request.Builder().url("http://test-url").build())
                .protocol(Protocol.HTTP_1_1)
                .code(401)
                .message("Unauthorized")
                .body(ResponseBody.create("Error", MediaType.get("text/plain")))
                .build();

        when(client.newCall(any())).thenReturn(mockCall);
        when(mockCall.execute()).thenReturn(mockResponse);

        assertThrows(IOException.class, () -> grokApiService.callGrok("Prompt"));
    }

    @Test
    void testCallGrok_missingKeyThrowsDescriptiveError() {
        // Reset: no stored key, no property key
        when(fileStorageService.getApiKey()).thenReturn(null);
        ReflectionTestUtils.setField(grokApiService, "apiKey", "");

        IOException ex = assertThrows(IOException.class, () -> grokApiService.callGrok("Prompt"));
        assertTrue(ex.getMessage().contains("MISSING_API_KEY"));
    }

    // ── resolveApiKey priority tests ──────────────────────────────────────────

    @Test
    void testCallGrok_usesStoredKeyOverPropertyKey() throws IOException {
        // Stored key should take priority
        when(fileStorageService.getApiKey()).thenReturn("gsk_stored-key");

        String mockResponseJson = "{\"choices\":[{\"message\":{\"content\":\"{\\\"ats_score\\\": 77}\"}}]}";
        Call mockCall = mock(Call.class);
        Response mockResponse = new Response.Builder()
                .request(new Request.Builder().url("http://test-url").build())
                .protocol(Protocol.HTTP_1_1)
                .code(200)
                .message("OK")
                .body(ResponseBody.create(mockResponseJson, MediaType.get("application/json")))
                .build();

        when(client.newCall(any())).thenReturn(mockCall);
        when(mockCall.execute()).thenReturn(mockResponse);

        // Capture the outgoing request to verify the Authorization header
        doAnswer(invocation -> mockCall).when(client).newCall(argThat(request ->
                "Bearer gsk_stored-key".equals(request.header("Authorization"))));

        String result = grokApiService.callGrok("Prompt");
        assertEquals("{\"ats_score\": 77}", result);
    }
}
