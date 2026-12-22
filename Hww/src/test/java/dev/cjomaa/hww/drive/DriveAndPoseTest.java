package dev.cjomaa.hww.drive;

import com.pedropathing.follower.Follower;
import com.pedropathing.paths.Path;
import dev.cjomaa.hww.core.Robot;
import dev.cjomaa.hww.utilities.Pose;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class DriveAndPoseTest {
    @Test
    void pathStartsFromTheHeadingOfASkippedSegment() {
        com.pedropathing.math.Pose here = new Pose(0, 0, 0).toPedro();
        Follower follower = mock(Follower.class);
        when(follower.pose()).thenReturn(here);
        PedroDrive drive = new PedroDrive(follower, mock(Robot.class));

        drive.lineTo(new Pose(0, 0, 90)).lineTo(new Pose(24, 0, 0)).keepHeading().start();

        ArgumentCaptor<Path> path = ArgumentCaptor.forClass(Path.class);
        verify(follower).follow(path.capture());
        assertEquals(Math.PI / 2, path.getValue().endPose().heading(), 1e-6);
    }
}
