package com.phigros.scoreeditor;

import android.content.Context;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

final class RootManager {
    static final String SAVE = "/data/user/0/com.PigeonGames.Phigros/shared_prefs/com.PigeonGames.Phigros.v2.playerprefs.xml";
    static final String GAME_PACKAGE = "com.PigeonGames.Phigros";
    private static final long ROOT_TIMEOUT_SECONDS = 20;

    private final Context context;
    private final File backupDirectory;
    private final Object rootModeLock = new Object();
    private volatile RootMode rootMode = RootMode.UNKNOWN;

    RootManager(Context context) {
        this.context = context.getApplicationContext();
        this.backupDirectory = new File(context.getFilesDir(), "score_backups");
        if (!backupDirectory.exists()) {
            backupDirectory.mkdirs();
        }
    }

    Result checkRoot() {
        synchronized (rootModeLock) {
            rootMode = RootMode.UNKNOWN;
        }
        Result result = runRoot("id");
        if (!result.ok) {
            return result;
        }
        if (!isRootIdentity(result.output)) {
            synchronized (rootModeLock) {
                rootMode = RootMode.UNAVAILABLE;
            }
            return new Result(false, result.output, "需要 root 权限");
        }
        return result;
    }

    boolean isGameRunning() {
        Result result = runRoot("pidof " + GAME_PACKAGE);
        return result.ok && !result.output.trim().isEmpty();
    }

    File stageSave() throws Exception {
        File staged = new File(context.getCacheDir(), "playerprefs.stage.xml");
        deleteQuietly(staged);
        String command = "cat " + quote(SAVE)
            + " > " + quote(staged.getAbsolutePath())
            + " && chown " + android.os.Process.myUid() + ":" + android.os.Process.myUid()
            + " " + quote(staged.getAbsolutePath())
            + " && chmod 600 " + quote(staged.getAbsolutePath());
        Result result = runRoot(command);
        if (!result.ok) {
            throw new Exception("没有读到 Phigros 成绩文件：" + result.errorText());
        }
        if (!staged.isFile() || staged.length() == 0) {
            throw new Exception("读取失败，请确认游戏已安装并授予 root 权限。");
        }
        return staged;
    }

    File createAutomaticBackup(boolean manual) throws Exception {
        String suffix = manual ? "手动" : "自动";
        String stamp = new SimpleDateFormat("yyyyMMdd-HHmmss-SSS", Locale.US).format(new Date());
        File target = new File(backupDirectory, "playerprefs-" + suffix + "-" + stamp + ".xml");
        String command = "cp " + quote(SAVE) + " " + quote(target.getAbsolutePath())
            + " && chown " + android.os.Process.myUid() + ":" + android.os.Process.myUid()
            + " " + quote(target.getAbsolutePath())
            + " && chmod 600 " + quote(target.getAbsolutePath());
        Result result = runRoot(command);
        if (!result.ok || !target.isFile() || target.length() == 0) {
            deleteQuietly(target);
            throw new Exception("备份没有创建成功：" + result.errorText());
        }
        trimAutomaticBackups();
        return target;
    }

    void installSave(File newSave, File backup) throws Exception {
        if (!newSave.isFile() || newSave.length() == 0) {
            throw new Exception("准备写入的成绩文件是空的，已取消修改。");
        }
        if (!backup.isFile() || backup.length() == 0) {
            throw new Exception("没有找到安全备份，已取消修改。");
        }
        File temp = new File(SAVE + ".score-editor.tmp");
        String command = "owner=$(stat -c '%u:%g' " + quote(SAVE) + ")"
            + " && cp " + quote(newSave.getAbsolutePath()) + " " + quote(temp.getAbsolutePath())
            + " && chown \"$owner\" " + quote(temp.getAbsolutePath())
            + " && chmod 660 " + quote(temp.getAbsolutePath())
            + " && (restorecon " + quote(temp.getAbsolutePath()) + " >/dev/null 2>&1 || true)"
            + " && mv -f " + quote(temp.getAbsolutePath()) + " " + quote(SAVE)
            + " && chown \"$owner\" " + quote(SAVE)
            + " && chmod 660 " + quote(SAVE)
            + " && restorecon " + quote(SAVE) + " >/dev/null 2>&1 || true";
        Result result = runRoot(command);
        if (!result.ok) {
            throw new Exception("成绩没有写入成功：" + result.errorText());
        }
    }

    void restoreBackup(File backup) throws Exception {
        if (!backup.isFile() || backup.length() == 0) {
            throw new Exception("找不到这份备份，可能已经被删除。");
        }
        createAutomaticBackup(false);
        File temp = new File(SAVE + ".score-editor-restore.tmp");
        String command = "owner=$(stat -c '%u:%g' " + quote(SAVE) + ")"
            + " && cp " + quote(backup.getAbsolutePath()) + " " + quote(temp.getAbsolutePath())
            + " && chown \"$owner\" " + quote(temp.getAbsolutePath())
            + " && chmod 660 " + quote(temp.getAbsolutePath())
            + " && (restorecon " + quote(temp.getAbsolutePath()) + " >/dev/null 2>&1 || true)"
            + " && mv -f " + quote(temp.getAbsolutePath()) + " " + quote(SAVE)
            + " && chown \"$owner\" " + quote(SAVE)
            + " && chmod 660 " + quote(SAVE)
            + " && restorecon " + quote(SAVE) + " >/dev/null 2>&1 || true";
        Result result = runRoot(command);
        if (!result.ok) {
            throw new Exception("没有恢复成功：" + result.errorText());
        }
    }

    List<BackupEntry> listBackups() {
        File[] files = backupDirectory.listFiles((dir, name) -> name.endsWith(".xml"));
        List<BackupEntry> entries = new ArrayList<>();
        if (files != null) {
            for (File file : files) {
                entries.add(new BackupEntry(file, file.lastModified(), file.length()));
            }
        }
        Collections.sort(entries, Comparator.comparingLong((BackupEntry entry) -> entry.time).reversed());
        return entries;
    }

    private void trimAutomaticBackups() {
        List<BackupEntry> entries = listBackups();
        int automaticCount = 0;
        for (BackupEntry entry : entries) {
            if (entry.file.getName().contains("-自动-")) {
                automaticCount++;
                if (automaticCount > 30) {
                    deleteQuietly(entry.file);
                }
            }
        }
    }

    private Result runRoot(String command) {
        RootMode mode = resolveRootMode();
        if (mode == RootMode.UNAVAILABLE) {
            return new Result(false, "", "需要 root 权限");
        }
        return executeRoot(mode, command);
    }

    private RootMode resolveRootMode() {
        RootMode cached = rootMode;
        if (cached != RootMode.UNKNOWN) {
            return cached;
        }
        synchronized (rootModeLock) {
            if (rootMode != RootMode.UNKNOWN) {
                return rootMode;
            }
            RootMode detected = probe(RootMode.MOUNT_MASTER)
                ? RootMode.MOUNT_MASTER
                : (probe(RootMode.DIRECT) ? RootMode.DIRECT : RootMode.UNAVAILABLE);
            rootMode = detected;
            return detected;
        }
    }

    private boolean probe(RootMode mode) {
        Result result = executeRoot(mode, "id");
        return result.ok && isRootIdentity(result.output);
    }

    private Result executeRoot(RootMode mode, String command) {
        Process process = null;
        try {
            List<String> arguments = new ArrayList<>();
            arguments.add("su");
            if (mode == RootMode.MOUNT_MASTER) {
                arguments.add("-M");
            }
            arguments.add("-c");
            arguments.add(command);

            process = new ProcessBuilder(arguments)
                .redirectErrorStream(true)
                .start();
            boolean finished = process.waitFor(ROOT_TIMEOUT_SECONDS, TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                return new Result(false, "", "等待 root 权限或命令执行超时");
            }
            String output = readFully(process.getInputStream());
            return new Result(process.exitValue() == 0, output, output);
        } catch (Exception error) {
            if (process != null) {
                process.destroyForcibly();
            }
            return new Result(false, "", error.getMessage() == null ? error.toString() : error.getMessage());
        }
    }

    private static boolean isRootIdentity(String output) {
        if (output == null) {
            return false;
        }
        String normalized = output.trim();
        return normalized.startsWith("uid=0(")
            || normalized.startsWith("uid=0 ")
            || normalized.equals("uid=0");
    }

    private static String readFully(InputStream input) throws Exception {
        try (InputStream source = input; ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[4096];
            int count;
            while ((count = source.read(buffer)) >= 0) {
                output.write(buffer, 0, count);
            }
            return output.toString(StandardCharsets.UTF_8.name());
        }
    }

    private static String quote(String value) {
        return "'" + value.replace("'", "'\\''") + "'";
    }

    private static void deleteQuietly(File file) {
        if (file != null && file.exists()) {
            file.delete();
        }
    }

    static final class Result {
        final boolean ok;
        final String output;
        final String error;

        Result(boolean ok, String output, String error) {
            this.ok = ok;
            this.output = output == null ? "" : output;
            this.error = error == null ? "" : error;
        }

        String errorText() {
            String text = error.trim().isEmpty() ? output.trim() : error.trim();
            return text.isEmpty() ? "需要 root 权限" : text;
        }
    }

    static final class BackupEntry {
        final File file;
        final long time;
        final long size;

        BackupEntry(File file, long time, long size) {
            this.file = file;
            this.time = time;
            this.size = size;
        }
    }

    private enum RootMode {
        UNKNOWN,
        MOUNT_MASTER,
        DIRECT,
        UNAVAILABLE
    }
}
