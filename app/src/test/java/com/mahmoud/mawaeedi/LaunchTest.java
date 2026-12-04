package com.mahmoud.mawaeedi;

import android.app.Activity;
import android.content.Intent;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class LaunchTest {
    @Test public void mainLaunches() {
        Activity a = Robolectric.buildActivity(MainActivity.class).create().start().resume().visible().get();
        assertNotNull(a);
    }
    @Test public void editLaunches() {
        Activity a = Robolectric.buildActivity(EditActivity.class).create().start().resume().visible().get();
        assertNotNull(a);
    }
    @Test public void ringLaunchesAndReceiver() {
        android.content.Context c = RuntimeEnvironment.getApplication();
        Appt a = new Appt(); a.id = 5; a.title = "x"; a.time = System.currentTimeMillis() + 5000;
        Appt.put(c, a);
        Scheduler.schedule(c, a);
        Activity r = Robolectric.buildActivity(RingActivity.class, new Intent().putExtra("id", 5L)).create().start().resume().visible().get();
        assertNotNull(r);
        Robolectric.buildService(RingService.class, new Intent(c, RingService.class).putExtra("id", 5L)).create().startCommand(0, 1);
    }
}
