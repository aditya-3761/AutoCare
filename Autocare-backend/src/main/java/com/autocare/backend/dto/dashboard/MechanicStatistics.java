
package com.autocare.backend.dto.dashboard;

public class MechanicStatistics {

    private long totalMechanics;
    private long availableMechanics;
    private long unavailableMechanics;

    public long getTotalMechanics() {
        return totalMechanics;
    }

    public void setTotalMechanics(long totalMechanics) {
        this.totalMechanics = totalMechanics;
    }

    public long getAvailableMechanics() {
        return availableMechanics;
    }

    public void setAvailableMechanics(long availableMechanics) {
        this.availableMechanics = availableMechanics;
    }

    public long getUnavailableMechanics() {
        return unavailableMechanics;
    }

    public void setUnavailableMechanics(long unavailableMechanics) {
        this.unavailableMechanics = unavailableMechanics;
    }
}
