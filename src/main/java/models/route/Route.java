package models.route;

public record Route(double distance, double duration) {
    public double getDurationMinutes() {
        return this.duration / 60;
    }
}

