package dev.spiritarts.alert;

/** The Minecraft clock as a card shows it: "8:31 P.M.". Tick 0 of a day is 6:00 A.M. */
public final class AlertTime {
    private AlertTime() {}

    public static String format(long timeOfDay) {
        long t = Math.floorMod(timeOfDay, 24000L);
        int hours24 = (int) ((t / 1000 + 6) % 24);
        int minutes = (int) ((t % 1000) * 60 / 1000);
        int hours12 = hours24 % 12 == 0 ? 12 : hours24 % 12;
        return hours12 + ":" + (minutes < 10 ? "0" : "") + minutes + (hours24 < 12 ? " A.M." : " P.M.");
    }
}
