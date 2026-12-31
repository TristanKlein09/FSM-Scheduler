package gui.controllers;

import auth.AuthService;
import client.HttpClient;
import com.calendarfx.model.Calendar;
import com.calendarfx.model.Entry;
import com.calendarfx.view.CalendarView;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.StackPane;

import com.calendarfx.model.CalendarSource;
import javafx.scene.layout.VBox;
import jobs.JobService;
import jobs.JobServiceInterface;
import models.server.HttpRequest;
import models.server.HttpResponse;
import models.server.HttpStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

public class CalendarController {

        private static final DateTimeFormatter TIME_INPUT_FORMAT = DateTimeFormatter.ofPattern("HH:mm").withResolverStyle(ResolverStyle.STRICT);
        private static final DateTimeFormatter SCHEDULED_TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

        private final long syncSleepInterval = 300000;


        @FXML
        private StackPane calendarContainer;
        @FXML
        private VBox jobVBox; //VBox with the job creation

        //Fields in create job
        @FXML
        private TextField title;
        @FXML
        private TextArea description;
        @FXML
        private TextField addressLine1;
        @FXML
        private TextField addressLine2;
        @FXML
        private TextField city;
        @FXML
        private TextField postCode;
        @FXML
        private ComboBox<String> priority;
        @FXML
        private DatePicker startTime;
        @FXML
        private TextField startTimeInput;
        @FXML
        private DatePicker endTime;
        @FXML
        private TextField endTimeInput;
        @FXML
        private TextField assignedTo;
        @FXML
        private Button createJobButton;

        @FXML
        private TabPane jobTabPane;
        @FXML
        private Tab viewJobTab;
        @FXML
        private Tab viewFormTab;
        @FXML
        private VBox viewJobVBox;
        @FXML
        private VBox viewFormVBox;

        @FXML
        private TitledPane formPane;
        @FXML
        private Button addQuestionButton;
        @FXML
        private VBox formVBox;
        @FXML
        private TextField formTitle;

        private CalendarView calendarView;
        private Calendar jobsCalendar;

        //List of all the questions
        private List<TextField> questions = new ArrayList<>();

        @FXML
        public void initialize() {
            calendarView = new CalendarView(); //Main calendarFX component
            //Disable CalendarFX's built-in creation
            calendarView.setEntryFactory(parameter -> null);

            jobsCalendar = new Calendar("Jobs"); //Calendar specifically for jobs
            jobsCalendar.setStyle(Calendar.Style.STYLE1); //Set colour style
            jobsCalendar.setReadOnly(true); //Will prevent the user from using built-in functionality to edit the calendar
            // Create a calendar source to group together calendars
            CalendarSource source = new CalendarSource("Field Service");
            source.getCalendars().add(jobsCalendar); //Add the jobs calendar to the calendar source
            calendarView.getCalendarSources().add(source);//Add the source to CalendarFX

            //Display the calendar
            calendarContainer.getChildren().add(calendarView);

            //Automatically display the week view
            calendarView.showWeekPage();

            //Load in all the jobs
            JobServiceInterface jobService = new JobService();

            //Loading the jobs should happen on a background thread
            Thread jobLoader = new Thread(
                    () -> jobService.loadAllJobs(this), "job-loader"
            );
            jobLoader.setDaemon(true);
            jobLoader.start();

            //Add option to the priority combobox
            priority.getItems().addAll(
                    "High",
                    "Medium",
                    "Low"
            );

            calendarView.setEntryDetailsCallback(param -> {
                Entry<String> entry = (Entry<String>) param.getEntry();

                loadEntryDetails(entry);

                return true;
            });

            //Thread to sync all the jobs automatically
            new Thread(() -> {
                try {
                    Thread.sleep(this.syncSleepInterval); //Waiting for a predefined amount of time
                    jobService.syncJobs(this);
                    System.out.println("Sync with the server complete");

                } catch (InterruptedException e) {
                    e.printStackTrace();
                    throw new RuntimeException(e);
                }
            }).start();
        }

        private void loadEntryDetails(Entry<String> jobEntry) {
            String jobJson = jobEntry.getUserObject(); //Gets the job JSON from the entry
            JsonObject jobJsonObject = JsonParser.parseString(jobJson).getAsJsonObject();

            //On a new thread send a request to retrieve the form
            CompletableFuture<JsonObject> formFuture = CompletableFuture.supplyAsync(() -> {
                HttpClient client = HttpClient.getInstance();
                HttpResponse response = client.getForm(String.valueOf(jobJsonObject.get("form_name")));

                //An error has occurred trying to retrieve the form
                if (!response.getStatus().equals(HttpStatus.OK)) {
                    Platform.runLater(() -> {
                        Alert formAlert = new Alert(Alert.AlertType.ERROR);
                        formAlert.setTitle("Form error");
                        formAlert.setHeaderText("Unable to retrieve form");
                        formAlert.setHeaderText("An error has occurred whilst trying to retrieve form: " +
                                String.valueOf(jobJsonObject.get("form_name")) + " from the server");
                        formAlert.showAndWait();
                    });

                    return null;
                }

                JsonObject formJsonObject = JsonParser.parseString(response.getBody()).getAsJsonObject();

                return formJsonObject;
            });

            JsonObject formJsonObject = formFuture.join();

            //Update the jobs tab
            viewJobVBox.getChildren().clear();
            viewJobVBox.getChildren().addAll(
                    new Label("Job Information"),
                    new Label("Title: " + jobJsonObject.get("title").getAsString()),
                    new Label("Description: " + jobJsonObject.get("description").getAsString()),
                    new Label("Priority: " + jobJsonObject.get("priority").getAsString()),
                    new Label("Status: " + jobJsonObject.get("status").getAsString()),
                    new Label("Scheduled start time: " + jobJsonObject.get("scheduled_start_time").getAsString()),
                    new Label("Scheduled end time: " + jobJsonObject.get("scheduled_end_time").getAsString()),
                    new Label("Actual start time: " + jobJsonObject.get("actual_start_time").getAsString()),
                    new Label("Actual end time: " + jobJsonObject.get("actual_end_time").getAsString()),
                    new Label("Form: " + jobJsonObject.get("form_name").getAsString()),
                    new Label("Assigned to: " + jobJsonObject.get("assigned_to").getAsString()),
                    new Label("Created by: " + jobJsonObject.get("created_by").getAsString()),
                    new Separator(),
                    new Label("Address"),
                    new Label("Address line 1: " + jobJsonObject.get("address_line_1").getAsString()),
                    new Label("Address line 2: " + jobJsonObject.get("address_line_2").getAsString()),
                    new Label("City: " + jobJsonObject.get("city").getAsString()),
                    new Label("Post code: " + jobJsonObject.get("post_code").getAsString())
            );

            //Update the forms tab
            viewFormVBox.getChildren().clear();
            if (formJsonObject != null) {
                //Iterates through all the properties in the form
                for (String property : formJsonObject.keySet()) {
                    viewFormVBox.getChildren().add(
                            new Label(property + ": " + formJsonObject.get(property).getAsString())
                    );
                }
            }

            jobTabPane.getSelectionModel().select(viewJobTab); //Select the job tab
        };

    /**
     * Collects the values from the text fields in the form section and parses them into the correct from json
     * @return A Json as a String
     */
    private String parseForm() {
        JsonObject form = new JsonObject();

        for (TextField question : questions) {
            String questionText = question.getText().trim();
            if (!questionText.isEmpty()) {
                form.addProperty(questionText, "");
            }
        }

        return form.toString();
    }

    /**
     * Collects the values from the text fields in the job section and parses them into the correct job json
     * @return A Json as a String
     */
    private String parseJob() {
        JsonObject job = new JsonObject();
        job.addProperty("title", title.getText().trim());
        job.addProperty("description", description.getText().trim());
        job.addProperty("priority", priority.getValue());
        job.addProperty("status", "");
        job.addProperty("scheduled_start_time", formatScheduledTime(startTime, startTimeInput));
        job.addProperty("scheduled_end_time", formatScheduledTime(endTime, endTimeInput));
        job.addProperty("actual_start_time", "");
        job.addProperty("actual_end_time", "");
        job.addProperty("form_name", formTitle.getText().trim());
        job.addProperty("assigned_to", assignedTo.getText().trim());
        job.addProperty("created_by", AuthService.getInstance().getUsername());
        job.addProperty("address_line_1", addressLine1.getText().trim());
        job.addProperty("address_line_2", addressLine2.getText().trim());
        job.addProperty("city", city.getText().trim());
        job.addProperty("post_code", postCode.getText().trim());

        return job.toString();
    }

    private String formatScheduledTime(DatePicker date, TextField time) {
        LocalDateTime scheduledTime = LocalDateTime.of(date.getValue(), LocalTime.parse(time.getText().trim(), TIME_INPUT_FORMAT));
        return scheduledTime.format(SCHEDULED_TIME_FORMAT);
    }

    /**
     * Converts a job into a CalendarFX entry and adds it to the calendar. The dates and times of the entry are the
     * scheduled dates and times of the jobs.
     * @param jobContent Content of the job
     */
    public void addJob(String jobContent) {
            JsonObject jobJsonObject = JsonParser.parseString(jobContent).getAsJsonObject();

            //Create an entry object
            Entry<String> job = new Entry<>(jobJsonObject.get("title").getAsString());
            job.setUserObject(jobJsonObject.toString()); //The job JSON is associated with the entry so can be retrieved later

            //Get the scheduled time
            String scheduledStart = jobJsonObject.get("scheduled_start_time").getAsString();
            String scheduledEnd = jobJsonObject.get("scheduled_end_time").getAsString();

            job.setInterval(
                    //Start date
                    LocalDate.of(Integer.parseInt(scheduledStart.substring(0, 4)),
                            Integer.parseInt(scheduledStart.substring(5, 7)), Integer.parseInt(scheduledStart.substring(8, 10))),
                    //Start time
                    LocalTime.of(Integer.parseInt(scheduledStart.substring(11, 13)),
                            Integer.parseInt(scheduledStart.substring(14,16))),
                    //End date
                    LocalDate.of(Integer.parseInt(scheduledEnd.substring(0, 4)),
                            Integer.parseInt(scheduledEnd.substring(5, 7)), Integer.parseInt(scheduledEnd.substring(8, 10))),
                    //End time
                    LocalTime.of(Integer.parseInt(scheduledEnd.substring(11, 13)),
                            Integer.parseInt(scheduledEnd.substring(14,16)))
            );

            //Set the location
            job.setLocation(jobJsonObject.get("address_line_1") + ", " + jobJsonObject.get("address_line_2") + ", " +
                    jobJsonObject.get("city") + ", " + jobJsonObject.get("post_code"));

            //Add the job to the calendar
            jobsCalendar.addEntry(job);
    }

    /**
     * Removes all the jobs from the calendar
     */
    public void removeAllJobs() {
        this.jobsCalendar.clear();
    }

    /**
     * Validates the input fields for the jobs and forms. Checks if any of the fields in the job are null,
     * apart from description and address line 2. Also checks if the time is in the correct format.
     * @return A List of Strings containing any errors
     */
    private List<String> validateFields() {
        List<String> errors = new ArrayList<>();

        if (title.getText().isBlank()) errors.add("Enter a job title");
        if (addressLine1.getText().isBlank()) errors.add("Enter address line 1");
        if (city.getText().isBlank()) errors.add("Enter a city");
        if (postCode.getText().isBlank()) errors.add("Enter a post code");
        if (priority.getValue() == null) errors.add("Choose a priority");
        if (assignedTo.getText().isBlank()) errors.add("Enter who the job is assigned to");
        if (startTime.getValue() == null) errors.add("Choose a start date");
        if (endTime.getValue() == null) errors.add("Choose an end date");
        LocalTime startClock = validateTime(startTimeInput, "start", errors);
        LocalTime endClock = validateTime(endTimeInput, "end", errors);

        if (startTime.getValue() != null && endTime.getValue() != null
                && startClock != null && endClock != null
                && LocalDateTime.of(endTime.getValue(), endClock)
                .isBefore(LocalDateTime.of(startTime.getValue(), startClock))) {
            errors.add("The end date and time must be on or after the start date and time");
        }

        return errors;
    }

    /**
     * Validates the time input to check it follows the correct formatting
     * @param timeInput
     * @param label whether the start or end time was used
     * @param errors A String List to add any errors to
     * @return
     */
    private LocalTime validateTime(TextField timeInput, String label, List<String> errors) {
        String value = timeInput.getText().trim();

        //Check for empty input
        if (value.isEmpty()) {
            errors.add("Choose a " + label + " time");
            return null;
        }

        //Checks if the time is formatted correctly
        try {
            return LocalTime.parse(value, TIME_INPUT_FORMAT);
        } catch (DateTimeParseException exception) {
            errors.add("Enter a valid " + label + " time in HH:mm format");
            return null;
        }
    }

    @FXML
    public void onCreateJobPressed() {
        //Validating input
        //Stores a list of the errors caused by invalid input to be displayed in alert box
        List<String> errors = validateFields();

        if (!errors.isEmpty()) { //If there are any errors create an alert box
            Alert jobAlert = new Alert(Alert.AlertType.WARNING);
            jobAlert.setTitle("Invalid job");
            jobAlert.setHeaderText("Please check the job details.");
            jobAlert.setContentText(String.join("\n", errors));
            jobAlert.showAndWait();
            return;
        }

        //Sync with server
        JobServiceInterface jobService = new JobService();
        jobService.syncJobs(this);

        //Reads all the information from the form field and processes it into a form json
        String form = parseForm();

        //Reads all the information from the job field  and processes it into a job json
        String job = parseJob();

        System.out.println(form);
        System.out.println(job);

        //TODO: Algorithm to check the job

        //Creates a new job on the server
        HttpClient client = HttpClient.getInstance();
        HttpResponse formResponse = client.createForm(formTitle.getText().replace(" ", "_").toLowerCase(), form);
        HttpResponse jobResponse = client.createJob(job);

        //Validating the response
        if (jobResponse.getStatus().equals(HttpStatus.CREATED)) { //Job has been created successfully so can be added to the calendar
            //Add job to the calendar
            addJob(job);
        } else if (jobResponse.getStatus().equals(HttpStatus.NOT_FOUND)) { //An error has occurred trying to locate a resource
            // Display an error message and do not add to calendar
            Alert userAlert = new Alert(Alert.AlertType.ERROR);
            userAlert.setTitle("Invalid Job");
            userAlert.setHeaderText("An error has occurred, please check job details");
            userAlert.setContentText(jobResponse.getBody());
            userAlert.showAndWait();
        }

    }

    /**
     * Adds a new text field to the forms' VBox. It also adds the new field to the questions list
     */
    @FXML
    public void onQuestionButtonPressed() {
        TextField titleField = new TextField();
        titleField.setPromptText("Question title");
        formVBox.getChildren().add(titleField);

        questions.add(titleField);
    }
}
