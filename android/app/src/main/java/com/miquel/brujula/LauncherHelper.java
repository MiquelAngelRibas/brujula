package com.miquel.brujula;

import android.content.ContentUris;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.provider.CalendarContract;

public final class LauncherHelper {
    private LauncherHelper() {}

    public static void openTarget(Context context, String target) {
        if (target == null) target = BrujulaConfig.TARGET_RESUMEN;

        switch (target) {
            case BrujulaConfig.TARGET_SALUD:
                if (!tryLaunchPackages(context, BrujulaConfig.PKG_SALUD_CANDIDATES)) {
                    openUrl(context, BrujulaConfig.getRemoteUrl(context, "salud", "url", BrujulaConfig.URL_SALUD));
                }
                break;

            case BrujulaConfig.TARGET_SNACKS:
                openUrl(context, BrujulaConfig.getRemoteUrl(context, "salud", "chipUrl", BrujulaConfig.URL_SNACKS));
                break;

            case BrujulaConfig.TARGET_ACADEMIA:
                openUrl(context, BrujulaConfig.getRemoteUrl(context, "academia", "url", BrujulaConfig.URL_ACADEMIA));
                break;

            case BrujulaConfig.TARGET_BIBLIOTECA:
                if (!tryLaunchPackages(context, new String[]{BrujulaConfig.PKG_BIBLIOTECA})) {
                    openUrl(context, BrujulaConfig.getRemoteUrl(context, "academia", "chipUrl", BrujulaConfig.URL_BIBLIOTECA));
                }
                break;

            case BrujulaConfig.TARGET_HOGAR: {
                String url = BrujulaConfig.getRemoteUrl(context, "hogar", "url", BrujulaConfig.HUB_URL + "#hogar");
                if (url.startsWith(BrujulaConfig.HUB_URL) || url.startsWith("#")) {
                    openMainApp(context, "hogar");
                } else {
                    openUrl(context, url);
                }
                break;
            }

            case BrujulaConfig.TARGET_AGUA: {
                String url = BrujulaConfig.getRemoteUrl(context, "hogar", "chipUrl", BrujulaConfig.HUB_URL + "#agua");
                if (url.startsWith(BrujulaConfig.HUB_URL) || url.startsWith("#")) {
                    openMainApp(context, "agua");
                } else {
                    openUrl(context, url);
                }
                break;
            }

            case BrujulaConfig.TARGET_CALENDAR:
                openAndroidCalendar(context);
                break;

            case BrujulaConfig.TARGET_RESUMEN:
            default:
                openMainApp(context, "");
                break;
        }
    }

    private static boolean tryLaunchPackages(Context context, String[] packages) {
        PackageManager pm = context.getPackageManager();
        for (String pkg : packages) {
            Intent launch = pm.getLaunchIntentForPackage(pkg);
            if (launch != null) {
                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                try {
                    context.startActivity(launch);
                    return true;
                } catch (Exception ignored) {
                }
            }
        }
        return false;
    }

    private static void openUrl(Context context, String url) {
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(i);
        } catch (Exception ignored) {
        }
    }

    private static void openAndroidCalendar(Context context) {
        try {
            Uri.Builder builder = CalendarContract.CONTENT_URI.buildUpon();
            builder.appendPath("time");
            ContentUris.appendId(builder, System.currentTimeMillis());
            Intent i = new Intent(Intent.ACTION_VIEW).setData(builder.build());
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(i);
        } catch (Exception e) {
            openMainApp(context, "");
        }
    }

    private static void openMainApp(Context context, String section) {
        Intent i = new Intent(context, MainActivity.class);
        i.putExtra("section", section);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        context.startActivity(i);
    }
}
