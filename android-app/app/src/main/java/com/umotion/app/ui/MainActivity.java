package com.umotion.app.ui;

import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.ViewCompat;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import androidx.navigation.ui.AppBarConfiguration;
import androidx.navigation.ui.NavigationUI;

import com.umotion.app.R;
import com.umotion.app.databinding.ActivityMainBinding;

import java.util.HashSet;
import java.util.Set;

/**
 * Single activity. Every screen is a Fragment in res/navigation/nav_graph.xml.
 * Owner: Member 1 (integration). Navigation/theme changes: Member 2 (UI lead).
 */
public class MainActivity extends AppCompatActivity {

    private NavController navController;
    private AppBarConfiguration appBarConfiguration;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ActivityMainBinding binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        setSupportActionBar(binding.toolbar);

        // The root layout (fitsSystemWindows) already leaves room for the system bar. Without this,
        // the bottom bar adds that space again and covers the bottom of every screen.
        ViewCompat.setOnApplyWindowInsetsListener(binding.bottomNav, (v, insets) -> insets);

        NavHostFragment navHostFragment = (NavHostFragment)
                getSupportFragmentManager().findFragmentById(R.id.nav_host_fragment);
        navController = navHostFragment.getNavController();

        // Bottom-nav tabs are top-level: no back arrow on them.
        Set<Integer> topLevel = new HashSet<>();
        topLevel.add(R.id.homeFragment);
        topLevel.add(R.id.timetableFragment);
        topLevel.add(R.id.routesFragment);
        topLevel.add(R.id.assistantFragment);
        topLevel.add(R.id.reportsFragment);
        topLevel.add(R.id.loginFragment);
        appBarConfiguration = new AppBarConfiguration.Builder(topLevel).build();

        NavigationUI.setupActionBarWithNavController(this, navController, appBarConfiguration);
        NavigationUI.setupWithNavController(binding.bottomNav, navController);

        // Hide the bottom bar on login, register, and mandatory first-time profile setup.
        navController.addOnDestinationChangedListener((controller, destination, args) -> {
            int id = destination.getId();
            boolean setupRequired = id == R.id.profileFragment
                    && args != null && args.getBoolean("setupRequired", false);
            boolean hideBottomNav = id == R.id.loginFragment
                    || id == R.id.registerFragment
                    || setupRequired;
            binding.bottomNav.setVisibility(hideBottomNav ? View.GONE : View.VISIBLE);
            if (getSupportActionBar() != null && setupRequired) {
                getSupportActionBar().setDisplayHomeAsUpEnabled(false);
            }
        });
    }

    @Override
    public boolean onSupportNavigateUp() {
        return NavigationUI.navigateUp(navController, appBarConfiguration)
                || super.onSupportNavigateUp();
    }
}
