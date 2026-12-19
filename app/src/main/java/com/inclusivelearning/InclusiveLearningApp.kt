// Application class for the Inclusive Learning Platform
// Provides Hilt dependency injection and initializes application-level components

import android.app.Application
import com.inclusivelearning.platform.R
import com.hilt.di.HiltAndroidApp

@HiltAndroidApp
class InclusiveLearningApp : Application() {

    // Application-level initialization
    override fun onCreate() {
        super.onCreate()
        // TODO: Initialize any analytics, crash reporting, or background services
        // Example: Crashlytics.initialize(this)
    }

    // Application-level dependencies can be provided here
    // or in the ApplicationContainer for feature-level modules
}