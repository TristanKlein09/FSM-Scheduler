package jobs;

import gui.controllers.CalendarController;

public interface JobServiceInterface {
    /**
     * Gets all the jobs from the database and puts them onto the calendar
     * @param controller The {@link CalendarController} which is needed to use the {@code addJob()} function so jobs can
     *                   be converted to entries and added to the database.
     */
    public void loadAllJobs(CalendarController controller);

    public void syncJobs(CalendarController controller);
}
