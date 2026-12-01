package com.hoatv.task.mgmt.entities;

import org.junit.jupiter.api.Test;

import java.util.concurrent.Callable;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TaskEntryCronTest {

    @Test
    void storesCronExpressionAndTimezone() {
        Callable<Void> handler = () -> null;
        TaskEntry taskEntry = new TaskEntry("cron-job", "action-manager", handler, 0, 0);

        taskEntry.setCronExpression("0 */5 * * * *");
        taskEntry.setTimezone("Asia/Ho_Chi_Minh");

        assertEquals("0 */5 * * * *", taskEntry.getCronExpression());
        assertEquals("Asia/Ho_Chi_Minh", taskEntry.getTimezone());
    }
}
