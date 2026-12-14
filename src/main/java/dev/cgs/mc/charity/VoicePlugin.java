package dev.cgs.mc.charity;

import com.breakfastquay.rubberband.RubberBandLiveShifter;
import de.maxhenkel.voicechat.api.VoicechatApi;
import de.maxhenkel.voicechat.api.VoicechatConnection;
import de.maxhenkel.voicechat.api.VoicechatPlugin;
import de.maxhenkel.voicechat.api.VoicechatServerApi;
import de.maxhenkel.voicechat.api.events.EventRegistration;
import de.maxhenkel.voicechat.api.events.MicrophonePacketEvent;
import de.maxhenkel.voicechat.api.events.VoicechatServerStartedEvent;
import de.maxhenkel.voicechat.api.opus.OpusDecoder;
import de.maxhenkel.voicechat.api.opus.OpusEncoder;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import javax.annotation.Nullable;
import java.util.concurrent.locks.ReentrantLock;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

public class VoicePlugin implements VoicechatPlugin, Listener {
  public static VoicechatApi voicechatApi;

  @Nullable public static VoicechatServerApi voicechatServerApi;

  public static class VoiceChangerState {
    public OpusDecoder decoder;
    public OpusEncoder encoder;
    public RubberBandLiveShifter rubberband;
    public float[] inputBuffer;
    public int inputSize;
    public float[] outputBuffer;
    public int outputSize;

    volatile double targetPitch = 1.0;   // written by main thread, read by mic thread
    double appliedPitch = 1.0;           // mic thread only, so no volatile needed

    final ReentrantLock lock = new ReentrantLock();
    boolean disposed = false;            // guarded by lock

    VoiceChangerState() {
      encoder = voicechatApi.createEncoder();
      decoder = voicechatApi.createDecoder();
      rubberband = new RubberBandLiveShifter(48000, 1, 0);
        if (rubberband.getBlockSize() != 512) {
        dispose();
        throw new IllegalStateException("unexpected block size " + rubberband.getBlockSize());
      }
      inputBuffer = new float[2048];
      outputBuffer = new float[2048];
      inputSize = 0;
      outputSize = 0;
    }

    // caller must hold the lock (or be the constructor)
    public void dispose() {
      if (disposed) return;
      disposed = true;
      encoder.close();
      decoder.close();
      rubberband.dispose();
    }
  }
  private static ConcurrentHashMap<UUID, VoiceChangerState> state;

  @EventHandler(priority = EventPriority.HIGHEST)
  public void onLogout(PlayerQuitEvent event) {
    UUID uuid = event.getPlayer().getUniqueId();
    VoiceChangerState v = state.remove(uuid);
    if (v == null) return;
    v.lock.lock();
    try {
      v.dispose();
    } finally {
      v.lock.unlock();
    }
  }

  @Override
  public void initialize(VoicechatApi api) {
    voicechatApi = api;
    state = new ConcurrentHashMap<>();
  }

  @Override
  public String getPluginId() {
    return CharityMain.PLUGIN_ID;
  }

  public static void trySetPitchScale(UUID who, double scale) {
    // COMMENT OUT TO PREVENT CRASH
    VoiceChangerState v = state.get(who);
    if (v == null) {
      if (Math.abs(1.0 - scale) < 0.02) return;
      v = state.computeIfAbsent(who, k -> new VoiceChangerState());
    }
    v.targetPitch = scale;
  }

  // public static void setPitchScale(UUID who, double scale) {
  //   VoiceChangerState v = state.get(who);
  //   if (v == null) {
  //     if (Math.abs(1.0 - scale) < 0.02) return;
  //     v = state.computeIfAbsent(who, k -> new VoiceChangerState());
  //   }
  //   v.lock.lock();
  //   try {
  //     if (!v.disposed) v.rubberband.setPitchScale(scale);
  //   } finally {
  //     v.lock.unlock();
  //   }
  // }

  @Override
  public void registerEvents(EventRegistration registration) {
    registration.registerEvent(VoicechatServerStartedEvent.class, this::onServerStarted);
    registration.registerEvent(MicrophonePacketEvent.class, this::onMicPacket);
  }

  private void onServerStarted(VoicechatServerStartedEvent event) {
    voicechatServerApi = event.getVoicechat();
  }

  private void onMicPacket(MicrophonePacketEvent event) {
    VoicechatConnection senderConnection = event.getSenderConnection();
    if (senderConnection == null) {
      return;
    }

    VoiceChangerState v = state.get(senderConnection.getPlayer().getUuid());
    if (v == null) return;

    v.lock.lock();
    try {
      if (v.disposed) return;

      double target = v.targetPitch;
      if (target != v.appliedPitch) {
        v.rubberband.setPitchScale(target);
        v.appliedPitch = target;
      }

      if (Math.abs(1.0 - target) < 0.02) {
        v.inputSize = 0;
        v.outputSize = 0;
        return;
      }

      byte[] opus = event.getPacket().getOpusEncodedData();
      if (opus.length <= 0) {
        v.decoder.resetState();
        v.encoder.resetState();
        v.inputSize = 0;
        v.outputSize = 0;
        return;
      }

      float[] pcm = shortsToFloats(v.decoder.decode(opus));
      if (pcm.length != 960) return;
      System.arraycopy(pcm, 0, v.inputBuffer, v.inputSize, 960);
      v.inputSize += 960;

      while (v.inputSize >= 512) {
        float[][] in = new float[1][512];
        System.arraycopy(v.inputBuffer, 0, in[0], 0, 512);
        float[][] out = new float[1][512];
        v.rubberband.shift(in, 0, out, 0);

        System.arraycopy(out[0], 0, v.outputBuffer, v.outputSize, 512);
        v.outputSize += 512;
        System.arraycopy(v.inputBuffer, 512, v.inputBuffer, 0, v.inputSize - 512);
        v.inputSize -= 512;
      }

      if (v.outputSize >= 960) {
        float[] toEncode = new float[960];
        System.arraycopy(v.outputBuffer, 0, toEncode, 0, 960);
        System.arraycopy(v.outputBuffer, 960, v.outputBuffer, 0, v.outputSize - 960);
        v.outputSize -= 960;
        event.getPacket().setOpusEncodedData(v.encoder.encode(floatsToShorts(toEncode)));
      } else {
        // Not enough data yet, encode silence
        event.getPacket().setOpusEncodedData(v.encoder.encode(new short[960]));
      }
    } finally {
      v.lock.unlock();
    }
  }
  public static float[] shortsToFloats(short[] input) {
    float[] output = new float[input.length];
    for (int i = 0; i < input.length; i++) {
      output[i] = input[i] / 32768.0f;
    }
    return output;
  }
  public static short[] floatsToShorts(float[] input) {
    short[] output = new short[input.length];
    for (int i = 0; i < input.length; i++) {
      float sample = input[i] * 32768.0f;

      // Clamp to avoid overflow
      if (sample > 32767.0f)
        sample = 32767.0f;
      if (sample < -32768.0f)
        sample = -32768.0f;

      output[i] = (short) sample;
    }
    return output;
  }
}
