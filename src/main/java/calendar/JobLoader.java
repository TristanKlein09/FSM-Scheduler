package calendar;

import client.HttpClient;
import gui.controllers.CalendarController;
import models.server.HttpRequest;
import models.server.HttpResponse;
import models.server.HttpStatus;

/**
 * The purpose of this class is to handle loading in the jobs from the database to display on the calendar
 */
public class JobLoader {

    //Get all the jobs from the server
    //Set each job as its own entry
    //Add them to the calendar
    public void loadAllJobsTest(CalendarController controller) {
        //Testing
        HttpClient client = HttpClient.getInstance();

        //Create a job
        String body = """
                {
                    "title": "Test_Job1",
                    "description": "Test description 1",
                    "address_line_1": "Test address line 1",
                    "address_line_2": "Test address line 2",
                    "city": "Test city",
                    "post_code": "Test post code",
                    "priority": "Test priority",
                    "status": "Test status",
                    "scheduled_start_time": "2026-12-18 09:00:00",
                    "scheduled_end_time": "2026-12-18 11:00:00",
                    "actual_start_time": "2026-12-18 09:00:00",
                    "actual_end_time": "2026-12-18 11:00:00",
                    "assigned_to": "Robin",
                    "created_by": "BatMan",
                    "form_name": "TestForm1"
                }""";

        HttpRequest createJobRequest = new HttpRequest("POST", "/models/jobs/Test_Job",
                "Scheduler", "application/json", "application/sjon", "keep-alive", body);

        //Load a job
        HttpRequest getJobRequest = new HttpRequest("GET", "/models/jobs/Test_Job", "Scheduler", "application/json",
                "application/json", "keep-alive", "");
        client.sendHttpRequestObj(createJobRequest);
        client.sendHttpRequestObj(getJobRequest);

        HttpResponse responsePost = client.createResponse();
        HttpResponse responseGet = client.createResponse();
        System.out.println("Body: " + responseGet.getBody());

        //Call a function in CalendarController to add and create an entry
        //CalendarController calendarController = new CalendarController();
        controller.addJob(responseGet.getBody());
    }

}
