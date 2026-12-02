package com.darkvenice.mcjukebox.audio;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;

import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

/**
 * Reads the Vorbis sample count from an Ogg container so the player can show
 * the real length of vanilla music files without relying on guessed durations.
 */
public final class OggDurationReader {
    private static final byte[] VORBIS_SIGNATURE = {
            'v', 'o', 'r', 'b', 'i', 's'
    };

    private OggDurationReader() {
    }

    public static long readDurationMillis(Identifier resourceId) {
        try (InputStream input = Minecraft.getInstance().getResourceManager().open(resourceId)) {
            byte[] data = input.readAllBytes();
            return parseDurationMillis(data);
        } catch (IOException | RuntimeException exception) {
            return 0L;
        }
    }

    static long parseDurationMillis(byte[] data) {
        if (data == null || data.length < 27) {
            return 0L;
        }

        long lastGranulePosition = -1L;
        long sampleRate = -1L;
        int offset = 0;

        while (offset + 27 <= data.length) {
            if (data[offset] != 'O' || data[offset + 1] != 'g'
                    || data[offset + 2] != 'g' || data[offset + 3] != 'S') {
                offset++;
                continue;
            }

            long granulePosition = readLittleEndianLong(data, offset + 6);
            if (granulePosition >= 0L) {
                lastGranulePosition = Math.max(lastGranulePosition, granulePosition);
            }

            int segmentCount = data[offset + 26] & 0xFF;
            int segmentTable = offset + 27;
            if (segmentTable + segmentCount > data.length) {
                return 0L;
            }

            int payloadOffset = segmentTable + segmentCount;
            int packetOffset = payloadOffset;
            ByteArrayOutputStream packet = new ByteArrayOutputStream(64);

            for (int segment = 0; segment < segmentCount; segment++) {
                int segmentLength = data[segmentTable + segment] & 0xFF;
                if (packetOffset + segmentLength > data.length) {
                    return 0L;
                }

                packet.write(data, packetOffset, segmentLength);
                packetOffset += segmentLength;

                if (segmentLength < 255) {
                    byte[] packetBytes = packet.toByteArray();
                    if (isVorbisIdentificationPacket(packetBytes)) {
                        sampleRate = readLittleEndianUnsignedInt(packetBytes, 12);
                    }
                    packet.reset();
                }
            }

            if (sampleRate > 0L && lastGranulePosition >= 0L) {
                // Keep scanning so the final Ogg page supplies the final sample count.
            }

            offset = packetOffset;
        }

        if (sampleRate <= 0L || lastGranulePosition <= 0L) {
            return 0L;
        }

        return (lastGranulePosition * 1000L) / sampleRate;
    }

    private static boolean isVorbisIdentificationPacket(byte[] packet) {
        if (packet.length < 16 || packet[0] != 1) {
            return false;
        }
        for (int i = 0; i < VORBIS_SIGNATURE.length; i++) {
            if (packet[i + 1] != VORBIS_SIGNATURE[i]) {
                return false;
            }
        }
        return true;
    }

    private static long readLittleEndianUnsignedInt(byte[] data, int offset) {
        return ((long) data[offset] & 0xFFL)
                | (((long) data[offset + 1] & 0xFFL) << 8)
                | (((long) data[offset + 2] & 0xFFL) << 16)
                | (((long) data[offset + 3] & 0xFFL) << 24);
    }

    private static long readLittleEndianLong(byte[] data, int offset) {
        long value = 0L;
        for (int i = 0; i < 8; i++) {
            value |= ((long) data[offset + i] & 0xFFL) << (i * 8);
        }
        return value;
    }
}
