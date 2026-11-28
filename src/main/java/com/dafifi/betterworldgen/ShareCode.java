package com.dafifi.betterworldgen;

import java.io.ByteArrayOutputStream;
import java.util.Base64;
import java.util.Locale;
import java.util.Optional;

/**
 * Short text codes such as {@code BWG2.AwAZ...} that let players share settings. Only non-default values are stored,
 * keyed by each setting's permanent {@link WorldgenSetting#code()}, so codes stay valid when settings are added later.
 *
 * <p>Version 2 stores each value as a variable-length number (block distances do not fit version 1's 16 bits).
 * Version 1 codes from mod 1.1.0 can still be read.
 */
public final class ShareCode {
    public static final String PREFIX = "BWG2.";
    private static final String PREFIX_V1 = "BWG1.";

    private ShareCode() {}

    public static String encode(GenerationConfig config) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        for (WorldgenSetting setting : WorldgenSetting.all()) {
            if (config.isVanilla(setting)) continue;
            if (setting.isDesigner() && !config.isDesigned()) continue;
            writeVarInt(bytes, setting.code());
            long value = Math.round(config.get(setting) * 100.0);
            writeVarInt(bytes, (value << 1) ^ (value >> 63));
        }
        byte[] payload = bytes.toByteArray();
        byte[] withChecksum = new byte[payload.length + 1];
        System.arraycopy(payload, 0, withChecksum, 0, payload.length);
        withChecksum[payload.length] = checksum(payload, payload.length);
        return PREFIX + Base64.getUrlEncoder().withoutPadding().encodeToString(withChecksum);
    }

    /** Parses a code; unknown settings from newer versions are skipped. Returns empty for anything malformed. */
    public static Optional<GenerationConfig> decode(String text) {
        String clean = text == null ? "" : text.strip();
        String prefix = clean.length() >= PREFIX.length() ? clean.substring(0, PREFIX.length()).toUpperCase(Locale.ROOT) : "";
        if (!prefix.equals(PREFIX) && !prefix.equals(PREFIX_V1)) return Optional.empty();
        byte[] data;
        try {
            data = Base64.getUrlDecoder().decode(clean.substring(PREFIX.length()));
        } catch (IllegalArgumentException exception) {
            return Optional.empty();
        }
        if (data.length == 0 || data[data.length - 1] != checksum(data, data.length - 1)) return Optional.empty();
        return prefix.equals(PREFIX) ? decodeV2(data) : decodeV1(data);
    }

    private static Optional<GenerationConfig> decodeV2(byte[] data) {
        GenerationConfig config = GenerationConfig.VANILLA;
        int[] position = {0};
        int end = data.length - 1;
        while (position[0] < end) {
            long code = readVarInt(data, position, end);
            long zigzag = readVarInt(data, position, end);
            if (code < 0 || zigzag < 0) return Optional.empty();
            long value = (zigzag >>> 1) ^ -(zigzag & 1);
            WorldgenSetting setting = WorldgenSetting.byCode((int) code);
            if (setting != null) config = config.with(setting, value / 100.0);
        }
        return Optional.of(config);
    }

    private static Optional<GenerationConfig> decodeV1(byte[] data) {
        if ((data.length - 1) % 3 != 0) return Optional.empty();
        GenerationConfig config = GenerationConfig.VANILLA;
        for (int i = 0; i + 2 < data.length; i += 3) {
            WorldgenSetting setting = WorldgenSetting.byCode(data[i] & 0xFF);
            short value = (short) (((data[i + 1] & 0xFF) << 8) | (data[i + 2] & 0xFF));
            if (setting != null) config = config.with(setting, value / 100.0);
        }
        return Optional.of(config);
    }

    private static void writeVarInt(ByteArrayOutputStream out, long value) {
        while ((value & ~0x7FL) != 0) {
            out.write((int) ((value & 0x7F) | 0x80));
            value >>>= 7;
        }
        out.write((int) value);
    }

    /** Returns -1 when the number runs past {@code end}. */
    private static long readVarInt(byte[] data, int[] position, int end) {
        long result = 0;
        for (int shift = 0; shift < 64; shift += 7) {
            if (position[0] >= end) return -1;
            byte b = data[position[0]++];
            result |= (long) (b & 0x7F) << shift;
            if ((b & 0x80) == 0) return result;
        }
        return -1;
    }

    private static byte checksum(byte[] data, int length) {
        int sum = 0x5A;
        for (int i = 0; i < length; i++) sum = (sum * 31 + (data[i] & 0xFF)) & 0xFF;
        return (byte) sum;
    }
}
