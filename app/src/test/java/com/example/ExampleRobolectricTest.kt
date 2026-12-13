package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.EnemyKind
import com.example.data.MapZone
import com.example.ui.AnimeWorldArt
import com.example.ui.OutfitStyleOption
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Pixel Vale", appName)
    assertEquals("FenrirDZ", context.getString(R.string.studio_name))
    assertEquals("An indie Algerian game developer", context.getString(R.string.studio_subtitle))
  }

  @Test
  fun `all zone maps enemy sprites outfits and hero portraits decode cleanly`() {
    val context = ApplicationProvider.getApplicationContext<Context>()

    MapZone.entries.forEach { zone ->
      val bmp = AnimeWorldArt.zoneMapBitmap(context, zone)
      assertNotNull("Missing zone map bitmap for $zone", bmp)
    }

    EnemyKind.entries.forEach { kind ->
      for (frame in 0..1) {
        val bmp = AnimeWorldArt.enemySprite(context, kind, frame)
        assertTrue("Expected painted 280x280 sprite for $kind frame $frame", bmp.width >= 200 && bmp.height >= 200)
      }
    }

    listOf("Male", "Female").forEach { gender ->
      OutfitStyleOption.entries.forEach { outfit ->
        assertNotNull(
          "Missing horizontal sheet for $outfit ($gender)",
          AnimeWorldArt.heroSpriteSheet(context, outfit.label, gender)
        )
        assertNotNull(
          "Missing vertical sheet for $outfit ($gender)",
          AnimeWorldArt.heroVerticalSpriteSheet(context, outfit.label, gender)
        )
      }
      assertNotNull(
        "Missing hero bust portrait for $gender",
        AnimeWorldArt.decodeHeroRacePortraitCell(
          context = context,
          gender = gender,
          race = "Elf",
          hairStyle = "Spiky Crest",
          hairColor = "Crimson Flame",
          eyeColor = "Amber Gold",
          faceFeature = "Warrior Scar",
          outfitStyle = "Knight Armor"
        )
      )
    }
  }
}
