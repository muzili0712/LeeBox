package com.fongmi.android.tv.player.my;

import com.leeleo.player.base.player.PlayerKernel;
import com.leeleo.player.kernel.PlayerKernelRegistry;

import java.util.Arrays;

public class PlayerKernelUtil {

    public static final int SYSTEM = 0;
    public static final int EXO = 1;
    public static final int IJK = 2;
    public static final int MPV = 3;
    public static final int VLC = 4;

    private static final int[] KERNELS = {SYSTEM, EXO, IJK, MPV, VLC};

    public static boolean isMedia3(int kernel) {
        return kernel == EXO;
    }

    public static boolean isAvailable(int kernel) {
        if (kernel == SYSTEM || kernel == EXO) return true;
        if (indexOf(kernel) < 0) return false;
        try {
            return PlayerKernelRegistry.isAvailable(toMyPlayerKernel(kernel));
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static int resolveAvailableKernel(int kernel) {
        if (isAvailable(kernel)) return kernel;
        int[] kernels = availableKernels();
        return kernels.length == 0 ? EXO : kernels[0];
    }

    public static int[] availableKernels() {
        boolean[] available = new boolean[kernelCount()];
        for (int kernel : KERNELS) available[kernel] = isAvailable(kernel);
        return availableKernels(available);
    }

    static int[] availableKernels(boolean[] available) {
        return Arrays.stream(KERNELS).filter(kernel -> kernel < available.length && available[kernel]).toArray();
    }

    public static PlayerKernel toMyPlayerKernel(int kernel) {
        if (kernel == SYSTEM) return PlayerKernel.SYSTEM;
        if (kernel == IJK) return PlayerKernel.IJK;
        if (kernel == MPV) return PlayerKernel.MPV;
        if (kernel == VLC) return PlayerKernel.VLC;
        return PlayerKernel.EXO;
    }

    public static int defaultDecode(int kernel, int fallback) {
        return kernel == IJK ? com.fongmi.android.tv.player.engine.PlayerEngine.SOFT : fallback;
    }

    public static boolean requiresFreshRenderSurface(int oldKernel, int newKernel) {
        return oldKernel == IJK && (newKernel == MPV || newKernel == VLC);
    }

    public static boolean requiresExternalAspectTransform(int kernel) {
        return kernel == SYSTEM || kernel == IJK;
    }

    public static int kernelCount() {
        return KERNELS.length;
    }

    public static int nextUntestedKernel(int current, boolean[] failed) {
        boolean[] available = new boolean[kernelCount()];
        for (int kernel : KERNELS) available[kernel] = isAvailable(kernel);
        return nextUntestedKernel(current, failed, available);
    }

    static int nextUntestedKernel(int current, boolean[] failed, boolean[] available) {
        if (failed == null || failed.length == 0) return -1;
        int start = indexOf(current);
        for (int offset = 1; offset <= KERNELS.length; offset++) {
            int kernel = KERNELS[(start + offset) % KERNELS.length];
            if (kernel >= failed.length) continue;
            if (kernel >= available.length || !available[kernel]) continue;
            if (!failed[kernel]) return kernel;
        }
        return -1;
    }

    private static int indexOf(int kernel) {
        for (int i = 0; i < KERNELS.length; i++) if (KERNELS[i] == kernel) return i;
        return -1;
    }
}
