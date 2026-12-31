package client;

import com.google.gson.Gson;
import gui.controllers.CalendarController;
import models.server.HttpRequest;
import models.server.HttpResponse;
import models.Pair;
import util.Util;

import java.io.*;
import java.net.Socket;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;

public class HttpClient {
    private static HttpClient instance;
    Socket clientSocket;
    private BufferedReader bufferedReader;
    private BufferedWriter bufferedWriter;

    public void startClient() {
        try {
            this.clientSocket =  new Socket(Util.retrieveProperty("server.ip"), Integer.parseInt(Util.retrieveProperty("server.port")));
            this.bufferedReader = new BufferedReader(new InputStreamReader(this.clientSocket.getInputStream()));
            this.bufferedWriter = new BufferedWriter(new OutputStreamWriter(this.clientSocket.getOutputStream()));
            System.out.println("Connected to server");

        } catch (Exception e) {
            System.out.println("Error in startClient() method");
            e.printStackTrace();
        }
    }

    /**
     *Responsible for disconnecting from the current server and connecting to a new server as specified by the {@code scheduler.properties}
     * file. Closes the current client socket, and creates a new one.
     */
    public void changeServer() {
        try {
            //Closing connections and flushing
            this.clientSocket.close(); //Closes the connection to the current server
            this.bufferedWriter.flush();
            this.bufferedWriter.close();
            this.bufferedReader.close();

            //Connecting to the new server
            this.clientSocket =  new Socket(Util.retrieveProperty("server.ip"), Integer.parseInt(Util.retrieveProperty("server.port")));
            this.bufferedReader = new BufferedReader(new InputStreamReader(this.clientSocket.getInputStream()));
            this.bufferedWriter = new BufferedWriter(new OutputStreamWriter(this.clientSocket.getOutputStream()));
            System.out.println("Connected to server");
        } catch (Exception e) {
            System.out.println("Error in changeServer() method");
            e.printStackTrace();
        }
    }

    /**
     * Responsible for parsing a {@link HttpRequest} object into a format that can be sent to the server.
     * @param httpRequest The {@link HttpRequest} object to be sent to the server.
     */
    public void sendHttpRequestObj(HttpRequest httpRequest) {
        try {
            System.out.println(httpRequest.getRequestLine());

            //Sending the request
            this.bufferedWriter.write(httpRequest.getRequest());
            this.bufferedWriter.write(httpRequest.getBody());
            this.bufferedWriter.flush();

        } catch (Exception e) {
            System.out.println("Error in sendHttpRequestObj() method: " + e.getMessage());
        }
    }

    /**
     * Responsible for reading the data send by the server and parsing it into a HttpResponse. It blocks
     * the program/thread until a response is received.
     * @return {@link HttpResponse}
     */
    public HttpResponse createResponse() {
        return new ResponseHandler(this.bufferedReader).createResponseObj();
    }

    /**
     * Responsible for handling the whole process of user login. Creates a response to be sent to the server and receives a response.
     * Updates the UI accordingly
     * @param username
     * @param password
     * @return {@link Pair}{@code <Boolean, String>} where the value is a boolean for if the login was successful, the key is a String to change the
     * prompt label to if the value is unsuccessful
     */
    public Pair<Boolean, String> login(String username, String password) throws ExecutionException, InterruptedException {
        //Use completable future as we are returning a value
        CompletableFuture<Pair<Boolean, String>> future = CompletableFuture.supplyAsync(() -> {
            Pair<Boolean, String> loginValid = null;
            try {
                createLoginRequest(username, password);
                HttpResponse response = createResponse();

                switch (response.getStatus()) {
                    case ACCEPTED:
                        loginValid = new Pair<Boolean, String>(true, "");
                        break;
                    case UNAUTHORIZED:
                        loginValid =  new Pair<Boolean, String>(false, "Wrong username or password");
                        break;
                    default: //Assume some error has occurred
                        loginValid =  new Pair<Boolean, String>(false, "An error has occurred, try again later");
                        break;
                }
            } catch (Exception e) {
                System.out.println("Error in login method");
                e.printStackTrace();
            }

            return loginValid;
        });

        return future.get();
    }

    /**
     *A method responsible solely for creating a HttpRequest object specific for user login
     * and then sending the request to the server.
     * @param username
     * @param password
     */
    public void createLoginRequest(String username, String password) {
        try {
            String body = new Gson().toJson(Map.of(
                    "username", username,
                    "password", password
            ));

            HttpRequest request = new HttpRequest("POST", "/models/login", "Desktop-scheduler", "text/plain", "application/json", "keep-alive", body);
            sendHttpRequestObj(request);

        } catch (Exception e) {
            System.out.println("Error in createLoginRequest() method: " + e.getMessage());
        }
    }

    /**
     * Sends a request to create a form and returns the server response.
     * @param formName Name of the form to create
     * @param body JSON body for the form
     * @return The server response
     */
    public HttpResponse createForm(String formName, String body) {
        HttpRequest request = new HttpRequest("POST", "/models/forms/" + formName, "Scheduler",
                "text/plain", "application/json", "keep-alive", body);
        sendHttpRequestObj(request);
        return createResponse();
    }

    /**
     * Sends a request to get a form and returns the server's response
     * @param formName The name of the form can be with or without underscores
     * @return
     */
    public HttpResponse getForm(String formName) {
        if (!formName.contains("_") ||formName.contains(" ")) { //Changes the form name to the correct format containing underscores
            formName = formName.replace(" ", "_");
        }

        formName = formName.replace("\"", "");

        HttpRequest request = new HttpRequest("GET", "/models/forms/" + formName, "Scheduler",
                "application/json", "text/plain", "keep-alive", "");
        sendHttpRequestObj(request);
        return createResponse();
    }

    /**
     * Sends a request to create a job and returns the server response.
     * @param body JSON body for the job
     * @return The server response
     */
    public HttpResponse createJob(String body) {
        HttpRequest request = new HttpRequest("POST", "/models/jobs", "Scheduler",
                "text/plain", "application/json", "keep-alive", body);
        sendHttpRequestObj(request);
        return createResponse();
    }

    //----- Getters and setters -----
    public static HttpClient getInstance() {
        if (instance == null) {
            instance = new HttpClient();
        }
        return instance;
    }


}
