package gui.controllers;

import com.calendarfx.model.Calendar;
import com.calendarfx.model.Entry;
import com.calendarfx.view.CalendarView;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.TextField;
import javafx.scene.control.TitledPane;
import javafx.scene.layout.StackPane;

import com.calendarfx.model.CalendarSource;
import javafx.scene.layout.VBox;
import jobs.JobService;
import jobs.JobServiceInterface;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

public class CalendarController {

        @FXML
        private StackPane calendarContainer;
        @FXML
        private VBox jobVBox; //VBox with the job creation
        @FXML
        private Button createJobButton;
        @FXML
        private TitledPane formPane;
        @FXML
        private Button addQuestionButton;
        @FXML
        private VBox formVBox;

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

            //Adds a listener to the formPane to detect if the form pane is expanded or not
            formPane.expandedProperty().addListener((observable, oldValue, newValue) -> {

            });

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

    @FXML
    public void onCreateJobPressed() {
        //Reads all the information from the form field and processes it into a form json

        //Reads all the information from the job field  and processes it into a job json

        //TODO: Algorithm to check the job

        //Creates a new job on the server

        //If successful adds the job to the calendar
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
