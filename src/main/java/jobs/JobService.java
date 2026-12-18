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
}
