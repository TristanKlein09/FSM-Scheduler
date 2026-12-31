package jobs;

import client.HttpClient;
import gui.controllers.CalendarController;
import javafx.application.Platform;
import models.server.HttpRequest;
import models.server.HttpResponse;

public class JobService implements JobServiceInterface {

    /**
     * Gets all the jobs from the database and puts them onto the calendar
     * @param controller The {@link CalendarController} which is needed to use the {@code addJob()} function so jobs can
     *                   be converted to entries and added to the database.
     */
    @Override
    public void loadAllJobs(CalendarController controller) {
        HttpClient client = HttpClient.getInstance();

        //Request to load all jobs
        HttpRequest getAllJobsRequest = new HttpRequest("GET", "/models/jobs", "Scheduler",
                "application/json", "text/plain" ,"keep-alive", "");
        client.sendHttpRequestObj(getAllJobsRequest);

        //Response from the server containing all the jobs
        HttpResponse allJobsResponse = client.createResponse();

        System.out.println(allJobsResponse.getBody());

        //Separate the body to get the individual jobs
        String[] jobs = allJobsResponse.getBody().trim().split("\\R");

        if (allJobsResponse.getBody() != null && !allJobsResponse.getBody().isBlank()) {
            for (String job : jobs) {
                //Running this on the JavaFX update thread
                Platform.runLater(() -> controller.addJob(job));
            }
        }
    }

    /**
     * Syncs jobs with the server. It deletes all of the jobs on the calendar, then retrieves
     * and adds all the jobs that are on the server to the calendar.
     * @param controller the CalendarController class
     */
    @Override
    public void syncJobs(CalendarController controller) {
        //Remove all the jobs on the calendar
        controller.removeAllJobs();

        //Request all the jobs
        loadAllJobs(controller);
    }
}
