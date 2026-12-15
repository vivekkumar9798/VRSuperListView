package com.tecorb.vrsuperlistview

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import com.tecorb.vrsuperlistview.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.xmlList.opens<XmlListActivity>()
        binding.xmlChat.opens<XmlChatActivity>()
        binding.composeList.opens<ComposeListActivity>()
        binding.composeChat.opens<ComposeChatActivity>()
    }

    private inline fun <reified T : Activity> View.opens() =
        setOnClickListener { startActivity(Intent(this@MainActivity, T::class.java)) }
}
