package juloo.keyboard2;

import android.content.res.Resources;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.IOException;
import java.io.BufferedReader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;

public class Emoji
{
  private final KeyValue _kv;
  private final String _name;

  protected Emoji(String glyph, String name)
  {
    this._kv = new KeyValue(glyph, KeyValue.Kind.String, 0, 0);
    this._name = name;
  }

  public KeyValue kv()
  {
    return _kv;
  }

  /** Lower-case English name from Unicode's emoji-test.txt. */
  public String name()
  {
    return _name;
  }


  private final static List<Emoji> _all = new ArrayList<>();
  private final static List<List<Emoji>> _groups = new ArrayList<>();
  private final static HashMap<String, Emoji> _stringMap = new HashMap<>();

  public static void init(Resources res)
  {
    if (!_all.isEmpty())
      return;

    try
    {
      InputStream inputStream = res.openRawResource(R.raw.emojis);
      BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream));
      String line;

      // Read emoji (until empty line). Each line is "glyph|name"; older data
      // files only contain the glyph.
      while (!(line = reader.readLine()).isEmpty())
      {
        int sep = line.indexOf('|');
        String glyph = sep < 0 ? line : line.substring(0, sep);
        String name = sep < 0 ? "" : line.substring(sep + 1);
        Emoji e = new Emoji(glyph, name);
        _all.add(e);
        _stringMap.put(glyph, e);
      }

      // Read group indices
      if ((line = reader.readLine()) != null)
      {
        String[] tokens = line.split(" ");
        int last = 0;
        for (int i = 1; i < tokens.length; i++)
        {
          int next = Integer.parseInt(tokens[i]);
          _groups.add(_all.subList(last, next));
          last = next;
        }
        _groups.add(_all.subList(last, _all.size()));
      }
    }
    catch (IOException e) { Logs.exn("Emoji.init() failed", e); }
  }

  public static int getNumGroups()
  {
    return _groups.size();
  }

  public static List<Emoji> getEmojisByGroup(int groupIndex)
  {
    return _groups.get(groupIndex);
  }

  public static Emoji getEmojiByString(String value)
  {
    return _stringMap.get(value);
  }

  /** All emojis whose English name contains [query] (case-insensitive). */
  public static List<Emoji> search(String query)
  {
    String needle = query.trim().toLowerCase(Locale.ROOT);
    List<Emoji> result = new ArrayList<>();
    if (needle.isEmpty())
      return result;
    for (Emoji e : _all)
      if (e._name.contains(needle))
        result.add(e);
    return result;
  }
}
