package com.dafifi.betterworldgen;

import java.io.ByteArrayOutputStream;
import java.util.Base64;
import java.util.Optional;

/**
 * Short text codes such as {@code BWG1.AwAZ...} that let players share settings. Only non-vanilla values are stored, keyed
 * by each setting's permanent {@link WorldgenSetting#code()}, so codes stay valid when settings are added later.
 */
public final class ShareCode {
    public static final String PREFIX = "BWG1.";

    private ShareCode() {}

    public static String encode(GenerationConfig config) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        for (WorldgenSetting setting : WorldgenSetting.all()) {
            if (config.isVanilla(setting)) continue;
            int value = (int) Math.round(config.get(setting) * 100.0);
            bytes.write(setting.code());
            bytes.write(value >> 8);
            bytes.write(value);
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
        if (!clean.regionMatches(true, 0, PREFIX, 0, PREFIX.length())) return Optional.empty();
        byte[] data;
        try {
            data = Base64.getUrlDecoder().decode(clean.substring(PREFIX.length()));
        } catch (IllegalArgumentException exception) {
            return Optional.empty();
        }
        if (data.length == 0 || (data.length - 1) % 3 != 0 || data[data.length - 1] != checksum(data, data.length - 1)) {
            return Optional.empty();
        }
        GenerationConfig config = GenerationConfig.VANILLA;
        for (int i = 0; i + 2 < data.length; i += 3) {
            WorldgenSetting setting = WorldgenSetting.byCode(data[i] & 0xFF);
            short value = (short) (((data[i + 1] & 0xFF) << 8) | (data[i + 2] & 0xFF));
            if (setting != null) config = config.with(setting, value / 100.0);
        }
        return Optional.of(config);
    }

    private static byte checksum(byte[] data, int length) {
        int sum = 0x5A;
        for (int i = 0; i < length; i++) sum = (sum * 31 + (data[i] & 0xFF)) & 0xFF;
        return (byte) sum;
    }
}
