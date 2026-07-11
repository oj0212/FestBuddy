#!/bin/bash
# Runs FestBuddy. Use --console for text mode, otherwise launches the GUI.
# Requires config.properties with your free Groq API key.
java -cp out festbuddy.Main "$@"
