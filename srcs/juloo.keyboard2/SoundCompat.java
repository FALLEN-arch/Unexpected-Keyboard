package juloo.keyboard2;

import android.content.Context;
import android.media.AudioManager;
import android.view.View;

/**
 * Key click sound. Uses the system sound effect rather than a bundled audio
 * file so the user's touch-sound setting, silent mode and volume are respected.
 */
public final class SoundCompat
{
  static AudioManager _audio_manager = null;

  public static void play_key_click(View v)
  {
    try
    {
      if (_audio_manager == null)
        _audio_manager = (AudioManager)v.getContext().getApplicationContext()
          .getSystemService(Context.AUDIO_SERVICE);
      if (_audio_manager != null)
        _audio_manager.playSoundEffect(AudioManager.FX_KEYPRESS_STANDARD);
    }
    catch (Exception e) {}
  }
}
