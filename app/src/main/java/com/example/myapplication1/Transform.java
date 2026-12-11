
package com.example.myapplication1;

import android.content.Context;
import android.os.Vibrator;

public class Transform {

    public static int parseIntOrDefault(
            String whatParse,
            int defaultValue
    ) {
        int parse;

        try {
            parse = Integer.parseInt(whatParse);
        } catch (NumberFormatException e) {
            parse = defaultValue;
        }

        return parse;
    }


    public static Boolean StringNoNull(String string) {

        if (string == null) {
            return false;
        } else {
            return string.length() != 0;
        }
    }


    public static void Vibrate(Context context) {

        long millis = 1000;

        Vibrator vibrator = (Vibrator)
                context.getSystemService(Context.VIBRATOR_SERVICE);

        if (vibrator != null && vibrator.hasVibrator()) {
            vibrator.vibrate(millis);
        }
    }
}
