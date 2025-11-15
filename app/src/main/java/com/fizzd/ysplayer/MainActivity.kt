package com.fizzd.ysplayer

import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.MenuItem
import android.widget.EditText
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.appcompat.app.ActionBarDrawerToggle
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.view.GravityCompat
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.RecyclerView
import com.fizzd.ysplayer.adapter.ConfigAdapter
import com.fizzd.ysplayer.adapter.VideoAdapter
import com.fizzd.ysplayer.adapter.VideoItemTouchHelperCallback
import com.fizzd.ysplayer.databinding.ActivityMainBinding
import com.fizzd.ysplayer.model.ConfigFile
import com.fizzd.ysplayer.model.VideoItem
import com.fizzd.ysplayer.ui.theme.YSPlayerTheme
import com.fizzd.ysplayer.utils.ConfigManager
import java.io.File

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var configManager: ConfigManager
    private lateinit var videoAdapter: VideoAdapter
    private lateinit var configAdapter: ConfigAdapter
    private lateinit var itemTouchHelper: ItemTouchHelper
    
    private var currentConfig: ConfigFile? = null
    private var currentConfigName: String = ""
    
    private val openVideoLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        // Handle result if needed
    }
    
    private val importConfigLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let { handleImportConfig(it) }
    }
    
    private val exportConfigLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        uri?.let { handleExportConfig(it) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        configManager = ConfigManager(this)
        
        setupToolbar()
        setupDrawer()
        setupVideoList()
        setupConfigList()
        setupButtons()
        
        loadConfigs()
        
        // 如果您想使用Compose，可以使用下面的代码替换上面的setContentView
        /*
        setContent {
            YSPlayerTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    Scaffold { innerPadding ->
                        Greeting(
                            name = "Android",
                            modifier = Modifier.padding(innerPadding)
                        )
                    }
                }
            }
        }
        */
    }
    
    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
    }
    
    private fun setupDrawer() {
        val toggle = ActionBarDrawerToggle(
            this,
            binding.drawerLayout,
            binding.toolbar,
            R.string.navigation_drawer_open,
            R.string.navigation_drawer_close
        )
        binding.drawerLayout.addDrawerListener(toggle)
        toggle.syncState()
    }
    
    private fun setupVideoList() {
        videoAdapter = VideoAdapter(
            mutableListOf(),
            onItemClick = { video -> openVideo(video) },
            onEditClick = { video -> showEditVideoDialog(video) },
            onStartDrag = { viewHolder -> itemTouchHelper.startDrag(viewHolder) }
        )
        
        binding.recyclerVideos.adapter = videoAdapter
        
        val callback = VideoItemTouchHelperCallback(videoAdapter)
        itemTouchHelper = ItemTouchHelper(callback)
        itemTouchHelper.attachToRecyclerView(binding.recyclerVideos)
    }
    
    private fun setupConfigList() {
        configAdapter = ConfigAdapter(
            mutableListOf(),
            currentConfigName,
            onConfigClick = { configName -> loadConfig(configName) }
        )
        
        binding.recyclerConfigs.adapter = configAdapter
    }
    
    private fun setupButtons() {
        binding.btnNewConfig.setOnClickListener {
            showNewConfigDialog()
        }
        
        binding.btnImportConfig.setOnClickListener {
            importConfigLauncher.launch("application/json")
        }
        
        binding.btnExportConfig.setOnClickListener {
            if (currentConfigName.isEmpty()) {
                Toast.makeText(this, "No configuration selected", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            
            exportConfigLauncher.launch("$currentConfigName.json")
        }
        
        binding.btnSettings.setOnClickListener {
            val intent = Intent(this, SettingsActivity::class.java)
            startActivity(intent)
        }
    }
    
    private fun loadConfigs() {
        val configs = configManager.getConfigFiles()
        configAdapter.updateConfigs(configs, currentConfigName)
        
        if (configs.isNotEmpty() && currentConfigName.isEmpty()) {
            loadConfig(configs[0].nameWithoutExtension)
        }
    }
    
    private fun loadConfig(configName: String) {
        val config = configManager.loadConfig(configName)
        if (config != null) {
            currentConfig = config
            currentConfigName = configName
            
            videoAdapter.updateVideos(config.videos)
            configAdapter.updateConfigs(configManager.getConfigFiles(), currentConfigName)
            
            binding.textEmpty.visibility = if (config.videos.isEmpty()) View.VISIBLE else View.GONE
            binding.drawerLayout.closeDrawer(GravityCompat.START)
        } else {
            Toast.makeText(this, "Failed to load configuration", Toast.LENGTH_SHORT).show()
        }
    }
    
    private fun showNewConfigDialog() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_new_config, null)
        val nameInput = dialogView.findViewById<EditText>(R.id.edit_config_name)
        val countInput = dialogView.findViewById<EditText>(R.id.edit_video_count)
        
        AlertDialog.Builder(this)
            .setTitle("Create New Configuration")
            .setView(dialogView)
            .setPositiveButton("Create") { _, _ ->
                val name = nameInput.text.toString()
                val countText = countInput.text.toString()
                
                if (name.isBlank()) {
                    Toast.makeText(this, "Name cannot be empty", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                
                val count = countText.toIntOrNull() ?: 0
                if (count <= 0) {
                    Toast.makeText(this, "Count must be greater than 0", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                
                val config = configManager.createNewConfig(name, count)
                currentConfig = config
                currentConfigName = name
                
                videoAdapter.updateVideos(config.videos)
                configAdapter.updateConfigs(configManager.getConfigFiles(), currentConfigName)
                
                binding.textEmpty.visibility = if (config.videos.isEmpty()) View.VISIBLE else View.GONE
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
    
    private fun showEditVideoDialog(video: VideoItem) {
        val dialogView = layoutInflater.inflate(R.layout.dialog_edit_video, null)
        val nameInput = dialogView.findViewById<EditText>(R.id.edit_video_name)
        val commentInput = dialogView.findViewById<EditText>(R.id.edit_video_comment)
        val pathInput = dialogView.findViewById<EditText>(R.id.edit_video_path)
        val subtitleInput = dialogView.findViewById<EditText>(R.id.edit_subtitle_path)
        
        nameInput.setText(video.name)
        commentInput.setText(video.comments)
        pathInput.setText(video.videoPath)
        subtitleInput.setText(video.subtitlePath)
        
        AlertDialog.Builder(this)
            .setTitle("Edit Video")
            .setView(dialogView)
            .setPositiveButton("Save") { _, _ ->
                video.name = nameInput.text.toString()
                video.comments = commentInput.text.toString()
                video.videoPath = pathInput.text.toString()
                video.subtitlePath = subtitleInput.text.toString()
                
                videoAdapter.notifyDataSetChanged()
                
                currentConfig?.let {
                    configManager.saveConfig(currentConfigName, it)
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
    
    private fun openVideo(video: VideoItem) {
        val intent = Intent(this, VideoPlayerActivity::class.java).apply {
            putExtra(VideoPlayerActivity.EXTRA_VIDEO, video)
        }
        openVideoLauncher.launch(intent)
    }
    
    private fun handleImportConfig(uri: Uri) {
        try {
            val inputStream = contentResolver.openInputStream(uri)
            val tempFile = File(cacheDir, "temp_config.json")
            inputStream?.use { input ->
                tempFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
            
            val configName = configManager.importConfig(tempFile.absolutePath)
            if (configName != null) {
                loadConfig(configName)
                Toast.makeText(this, "Configuration imported successfully", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "Failed to import configuration", Toast.LENGTH_SHORT).show()
            }
            
            tempFile.delete()
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "Error importing configuration", Toast.LENGTH_SHORT).show()
        }
    }
    
    private fun handleExportConfig(uri: Uri) {
        try {
            val outputStream = contentResolver.openOutputStream(uri)
            outputStream?.use { output ->
                val configFile = File(configManager.getConfigFiles().find { it.nameWithoutExtension == currentConfigName }?.absolutePath ?: "")
                if (configFile.exists()) {
                    configFile.inputStream().use { input ->
                        input.copyTo(output)
                    }
                    Toast.makeText(this, "Configuration exported successfully", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this, "Configuration file not found", Toast.LENGTH_SHORT).show()
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "Error exporting configuration", Toast.LENGTH_SHORT).show()
        }
    }
    
    override fun onBackPressed() {
        if (binding.drawerLayout.isDrawerOpen(GravityCompat.START)) {
            binding.drawerLayout.closeDrawer(GravityCompat.START)
        } else {
            super.onBackPressed()
        }
    }
    
    override fun onPause() {
        super.onPause()
        currentConfig?.let {
            configManager.saveConfig(currentConfigName, it)
        }
    }
}

@Composable
fun Greeting(name: String, modifier: Modifier = Modifier) {
    Text(
        text = "Hello $name!",
        modifier = modifier
    )
}

@Preview(showBackground = true)
@Composable
fun GreetingPreview() {
    YSPlayerTheme {
        Greeting("Android")
    }
}

