package com.botanix.controller;

import com.botanix.models.Plant;

/**
 * Optional lifecycle hook implemented by module controllers to refresh live data
 * or release camera resources when switching screens.
 */
public interface ViewLifecycle {
    default void onViewActivated(Plant selectedPlant) {
    }

    default void onViewDeactivated() {
    }
}
