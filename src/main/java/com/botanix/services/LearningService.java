package com.botanix.services;

import com.botanix.database.ActivityDao;
import com.botanix.database.LearningModuleDao;
import com.botanix.models.LearningModule;

import java.util.List;

/**
 * Manages botanical curriculum modules and completion tracking.
 */
public class LearningService {

    private final LearningModuleDao learningModuleDao;
    private final ActivityDao activityDao;

    public LearningService(LearningModuleDao learningModuleDao, ActivityDao activityDao) {
        this.learningModuleDao = learningModuleDao;
        this.activityDao = activityDao;
    }

    public List<LearningModule> getAllModules() {
        return learningModuleDao.findAllOrdered();
    }

    public void markModuleCompleted(LearningModule module, boolean completed) {
        learningModuleDao.setCompleted(module.getId(), completed);
        module.setCompleted(completed);
        if (completed) {
            activityDao.record("LEARNING", "Completed lesson: " + module.getTitle(), module.getTitle());
        }
    }

    public int getCompletedCount() {
        return learningModuleDao.countCompleted();
    }

    public int getTotalCount() {
        return learningModuleDao.countTotal();
    }
}
