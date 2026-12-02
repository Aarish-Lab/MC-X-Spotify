package com.darkvenice.mcjukebox.audio;

import java.io.IOException;
import java.io.InputStream;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.Sound;

/** Reads the exact Ogg/Vorbis duration from a sound resource's granule position. */
public final class OggDurationReader {
    private static final byte[] VORBIS_SIGNATURE = {'v', 'o', 'r', 'b', 'i', 's'};

    private OggDurationReader() {
    }

    public static long readDurationMillis(Sound sound) {
        if (sound == null) {
            return 0L;
        }

        // Sound.getPath() is the same resource identifier passed to Minecraft's
        // SoundBufferLibrary when it decodes this audio file.
        try (InputStream input = Minecraft.getInstance().getResourceManager().open(sound.getPath())) {
            return parseDurationMillis(input.readAllBytes());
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
            int packetLength = 0;

            for (int segment = 0; segment < segmentCount; segment++) {
                int segmentLength = data[segmentTable + segment] & 0xFF;
                if (packetOffset + segmentLength > data.length) {
                    return 0L;
                }

                // The Vorbis identification header is the first packet and is
                // short enough to fit in the first Ogg page for Minecraft assets.
                if (sampleRate <= 0L && packetLength + segmentLength >= 16) {
                    int packetStart = packetOffset - packetLength;
                    int firstPacketLength = packetLength + segmentLength;
                    if (isVorbisIdentificationPacket(data, packetStart, firstPacketLength)) {
                        sampleRate = readLittleEndianUnsignedInt(data, packetStart + 12);
                    }
                }

                packetOffset += segmentLength;
                packetLength += segmentLength;
                if (segmentLength < 255) {
                    packetLength = 0;
                }
            }

            offset = packetOffset;
        }

        if (sampleRate <= 0L || lastGranulePosition <= 0L) {
            return 0L;
        }
        return (lastGranulePosition * 1000L) / sampleRate;
    }

    private static boolean isVorbisIdentificationPacket(byte[] data, int offset, int length) {
        if (length < 16 || offset < 0 || offset + length > data.length || data[offset] != 1) {
            return false;
        }
        for (int i = 0; i < VORBIS_SIGNATURE.length; i++) {
            if (data[offset + 1 + i] != VORBIS_SIGNATURE[i]) {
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
