package com.example.simple_backconnect;

import androidx.appcompat.app.AppCompatActivity;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {

    private EditText editTextNumber1, editTextNumber2;
    private Button buttonAdd;
    private TextView textViewResult;

    // Use a background thread to handle network requests
    private final ExecutorService executorService = Executors.newSingleThreadExecutor();
    private final Handler handler = new Handler(Looper.getMainLooper());

    // IMPORTANT: Replace with your PythonAnywhere URL
    private static final String API_URL = "http://bhasurapraneeth.pythonanywhere.com/add";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        editTextNumber1 = findViewById(R.id.editTextNumber1);
        editTextNumber2 = findViewById(R.id.editTextNumber2);
        buttonAdd = findViewById(R.id.buttonAdd);
        textViewResult = findViewById(R.id.textViewResult);

        buttonAdd.setOnClickListener(v -> {
            String num1Str = editTextNumber1.getText().toString();
            String num2Str = editTextNumber2.getText().toString();

            if (num1Str.isEmpty() || num2Str.isEmpty()) {
                Toast.makeText(MainActivity.this, "Please enter both numbers", Toast.LENGTH_SHORT).show();
                return;
            }

            // Start the background task to call the API
            sendAddRequest(num1Str, num2Str);
        });
    }

    private void sendAddRequest(String num1Str, String num2Str) {
        // Run the network operation on a background thread
        executorService.execute(() -> {
            HttpURLConnection urlConnection = null;
            try {
                // 1. Create URL and Connection
                URL url = new URL(API_URL);
                urlConnection = (HttpURLConnection) url.openConnection();

                // 2. Set request properties
                urlConnection.setRequestMethod("POST");
                urlConnection.setRequestProperty("Content-Type", "application/json; utf-8");
                urlConnection.setRequestProperty("Accept", "application/json");
                urlConnection.setDoOutput(true); // We are sending data (body)

                // 3. Create JSON object to send
                JSONObject jsonParam = new JSONObject();
                jsonParam.put("number1", Double.parseDouble(num1Str));
                jsonParam.put("number2", Double.parseDouble(num2Str));

                // 4. Send the POST request
                try (OutputStream os = urlConnection.getOutputStream()) {
                    byte[] input = jsonParam.toString().getBytes("utf-8");
                    os.write(input, 0, input.length);
                }

                // 5. Read the response
                int responseCode = urlConnection.getResponseCode();
                if (responseCode == HttpURLConnection.HTTP_OK) {
                    try (BufferedReader br = new BufferedReader(
                            new InputStreamReader(urlConnection.getInputStream(), "utf-8"))) {
                        StringBuilder response = new StringBuilder();
                        String responseLine;
                        while ((responseLine = br.readLine()) != null) {
                            response.append(responseLine.trim());
                        }

                        // Parse the JSON response
                        JSONObject jsonResponse = new JSONObject(response.toString());
                        double sum = jsonResponse.getDouble("sum");

                        // Update the UI on the main thread
                        handler.post(() -> textViewResult.setText("Sum: " + sum));
                    }
                } else {
                    // Handle server errors
                    Log.e("API_CALL", "Server returned error code: " + responseCode);
                    handler.post(() -> textViewResult.setText("Error: Server returned " + responseCode));
                }

            } catch (Exception e) {
                Log.e("API_CALL", "Error during API call", e);
                handler.post(() -> textViewResult.setText("Error: " + e.getMessage()));
            } finally {
                if (urlConnection != null) {
                    urlConnection.disconnect();
                }
            }
        });
    }
}