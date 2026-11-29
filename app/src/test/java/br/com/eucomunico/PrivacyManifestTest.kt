package br.com.eucomunico

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith

/** Verifica o manifesto já mesclado com o das bibliotecas. */
@RunWith(AndroidJUnit4::class)
class PrivacyManifestTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun `nao pede internet nem outras permissoes do sistema`() {
        val info = context.packageManager
            .getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS)
        val requested = info.requestedPermissions.orEmpty()
            // Permissão interna que o AndroidX declara para o próprio app.
            .filterNot { it.startsWith(context.packageName) }

        assertEquals(emptyList<String>(), requested)
    }

    @Test
    fun `backup desativado`() {
        val flags = context.applicationInfo.flags
        assertFalse(flags and ApplicationInfo.FLAG_ALLOW_BACKUP != 0)
    }
}
