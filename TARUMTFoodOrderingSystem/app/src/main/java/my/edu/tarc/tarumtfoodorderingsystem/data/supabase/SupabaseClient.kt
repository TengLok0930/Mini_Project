package my.edu.tarc.tarumtfoodorderingsystem.data.supabase

import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.functions.Functions
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.storage.Storage
import my.edu.tarc.tarumtfoodorderingsystem.BuildConfig

object SupabaseClient {
    val supabase = createSupabaseClient(
        supabaseUrl = BuildConfig.SUPABASE_URL,
        supabaseKey = BuildConfig.SUPABASE_KEY
    ) {
        install(Postgrest)
        install(Storage)
        install(Functions)
    }
}