package com.createplus.skythrottle;

/** Run by build.py before packaging; fails the build if the redraw decision is wrong. */
public final class SkyThrottleCheck {
    public static void main(String[] args) {
        check(!SkyThrottle.skipRedraw(false, 100, 100), "the first draw must run");
        check(SkyThrottle.skipRedraw(true, 100, 100), "the same tick is skipped");
        check(SkyThrottle.skipRedraw(true, 119, 100), "a redraw inside the interval is skipped");
        check(!SkyThrottle.skipRedraw(true, 120, 100), "it redraws once the interval passes");
        check(!SkyThrottle.skipRedraw(true, 50, 100), "a world with an earlier clock must redraw");
        check(!SkyThrottle.skipRedraw(false, 100, 100, true), "the first draw must run in ground vanilla dim");
        check(SkyThrottle.skipRedraw(true, 1000, 100, true), "subsequent draws in ground vanilla dim are skipped");
        check(SkyThrottle.skipRedraw(true, 119, 100, false), "outside ground vanilla dim skips inside interval");
        check(!SkyThrottle.skipRedraw(true, 120, 100, false), "outside ground vanilla dim redraws once interval passes");
        System.out.println("SkyThrottle self-check passed");
    }

    private static void check(boolean ok, String what) {
        if (!ok) {
            throw new AssertionError(what);
        }
    }
}
