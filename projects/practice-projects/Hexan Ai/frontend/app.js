// ==========================================================
// 1. GLOBAL DATABASE INITIALIZATION & BASE CONCEPT ENTRIES
// ==========================================================
window.largeQaDatabase = {
    "who are you": "I am Hexan AI, an advanced backend intelligence assistant built with clear modular components using Hexagonal Architecture.",
    "what is hexagonal architecture": "Hexagonal Architecture (Ports and Adapters) isolates the core business logic from databases, user interfaces, or external frameworks.",
    "what is encapsulation": "The bundling of data fields and methods that operate on that data inside a single unit, restricting direct access from outside components.",
    "help": "I am running entirely offline with an integrated search engine tool. You can ask me natural questions like: 'tell me about encapsulation'!",
    "what is spring boot": "Spring Boot is an open-source Java framework used to build microservices and standalone production-ready web applications.",
    "what is maven": "Maven is a build automation tool used primarily for Java projects to manage library dependencies and compile packages cleanly.",
    "what is an api": "An Application Programming Interface (API) is a set of rules and definitions that allows different software applications to communicate with each other."
};

// Map greeting variants cleanly to our baseline dictionary memory layer
var greetings = ["hello", "hi", "hey", "greetings", "good morning", "good afternoon", "good evening", "yo", "sup", "hello there"];
greetings.forEach(function(greet) {
    window.largeQaDatabase[greet] = "Hello! Your greeting was parsed cleanly by Hexan AI. Ask me something like 'what is encapsulation' or 'what is hexagonal architecture' to see my internal search engine extract the right answer!";
});

// ==========================================================
// 2. HOISTED INTERFACE RENDERING HANDLERS (Must Load Instantly)
// ==========================================================
window.appendMessage = function (sender, rawText) {
    var chatContainer = document.getElementById('chatEngineContainer');
    if (!chatContainer) return;

    var block = document.createElement('div');
    block.className = 'speech-block ' + (sender || 'ai');

    var avatar = document.createElement('div');
    avatar.className = 'avatar';
    avatar.innerText = sender === 'user' ? 'U' : 'H';

    var bubble = document.createElement('div');
    bubble.className = 'bubble';

    var mdWrapper = document.createElement('div');
    mdWrapper.className = 'markdown-body';

    var paragraph = document.createElement('p');
    paragraph.innerText = rawText || '';
    mdWrapper.appendChild(paragraph);

    bubble.appendChild(mdWrapper);
    block.appendChild(avatar);
    block.appendChild(bubble);
    chatContainer.appendChild(block);
    chatContainer.scrollTop = chatContainer.scrollHeight;
};

window.createLoader = function () {
    var chatContainer = document.getElementById('chatEngineContainer');
    if (!chatContainer) return;

    var block = document.createElement('div');
    block.className = 'speech-block ai';
    block.id = 'activeLoader';
    block.innerHTML = '<div class="avatar">H</div><div class="bubble"><div class="typing-dots"><span></span><span></span><span></span></div></div>';
    chatContainer.appendChild(block);
    chatContainer.scrollTop = chatContainer.scrollHeight;
};

window.removeLoader = function () {
    var loader = document.getElementById('activeLoader');
    if (loader && loader.parentNode) { 
        loader.parentNode.removeChild(loader); 
    }
};

// ==========================================================
// 3. TRANSACTION DISPATCH CONTROLLERS
// ==========================================================
window.processUserSubmit = function () {
    var inputField = document.getElementById('userInputField');
    if (!inputField) return;
    
    var promptMessage = inputField.value.trim();
    if (!promptMessage) return;

    window.appendMessage('user', promptMessage);
    inputField.value = '';
    inputField.style.height = "22px";

    window.createLoader();

    setTimeout(function () {
        window.removeLoader();
        
        var cleanQuery = promptMessage.toLowerCase().trim().replace(/[?.,!]/g, "");
        var modelSelect = document.getElementById('modelSelect');
        var currentModel = modelSelect ? modelSelect.value : 'gpt-4o';
        var isGemini = (currentModel === 'gemini-pro');

        // Step A: Precise key matches check
        if (window.largeQaDatabase.hasOwnProperty(cleanQuery)) {
            var directReply = window.largeQaDatabase[cleanQuery];
            if (isGemini) directReply = "[Gemini Pro Engine]\n\n" + directReply;
            window.appendMessage('ai', directReply);
            return;
        }

        // Step B: Keyword Search Engine Scoping
        var bestMatchKey = null;
        var highestScore = 0;
        var queryWords = cleanQuery.split(" ");
        var databaseKeys = Object.keys(window.largeQaDatabase);

        for (var i = 0; i < databaseKeys.length; i++) {
            var key = databaseKeys[i];
            var matchScore = 0;

            for (var j = 0; j < queryWords.length; j++) {
                if (queryWords[j].length > 2 && key.includes(queryWords[j])) {
                    matchScore += 1;
                }
            }

            if (matchScore > highestScore) {
                highestScore = matchScore;
                bestMatchKey = key;
            }
        }

        if (highestScore > 0 && bestMatchKey) {
            var searchResult = window.largeQaDatabase[bestMatchKey];
            if (isGemini) {
                searchResult = "[Gemini Search Optimizer Match via '" + bestMatchKey + "']:\n\n" + searchResult;
            } else {
                searchResult = "[Search Engine Match Found]:\n\n" + searchResult;
            }
            window.appendMessage('ai', searchResult);
            return;
        }

        // Step C: Fallback string mapping if matches draw blank
        if (isGemini) {
            window.appendMessage('ai', "[Gemini Pro Node]\n\nI automatically searched my indices for \"" + promptMessage + "\", but did not extract a match. Try asking keywords like 'encapsulation' or 'spring boot'.");
        } else {
            window.appendMessage('ai', "[" + currentModel + "] Search engine match not found for: \"" + promptMessage + "\". Try asking about standard definitions like 'what is encapsulation'.");
        }
    }, 600);
};

window.clearChat = function () {
    var chatContainer = document.getElementById('chatEngineContainer');
    if (!chatContainer) return;
    chatContainer.innerHTML = '<div class="speech-block ai"><div class="avatar">H</div><div class="bubble"><div class="markdown-body"><p>Conversation memory flushed. Search indexes cleared and standing by ready.</p></div></div></div>';
};

// ==========================================================
// 4. ELEMENT SYNC LISTENERS ATTACHMENT Phase
// ==========================================================
document.addEventListener("DOMContentLoaded", function () {
    var inputField = document.getElementById('userInputField');
    var themeToggle = document.getElementById('themeToggle');
    var modelSelect = document.getElementById('modelSelect');
    var activeModelLabel = document.getElementById('activeModelLabel');
    var tempRange = document.getElementById('tempRange');
    var tempValue = document.getElementById('tempValue');
    var tokenRange = document.getElementById('tokenRange');
    var tokenValue = document.getElementById('tokenValue');

    if (modelSelect) {
        var missingGemini = true;
        for (var optionIdx = 0; optionIdx < modelSelect.options.length; optionIdx++) {
            if (modelSelect.options[optionIdx].value === 'gemini-pro') {
                missingGemini = false;
                break;
            }
        }
        if (missingGemini) {
            var geminiOption = document.createElement('option');
            geminiOption.value = 'gemini-pro';
            geminiOption.text = 'Google Gemini Pro (Advanced)';
            modelSelect.appendChild(geminiOption);
        }

        modelSelect.addEventListener('change', function (e) {
            if (activeModelLabel && e.target.selectedIndex !== -1) { 
                activeModelLabel.innerText = e.target.options[e.target.selectedIndex].text; 
            }
        });
    }

    if (tempRange && tempValue) { tempRange.addEventListener('input', function (e) { tempValue.innerText = e.target.value; }); }
    if (tokenRange && tokenValue) { tokenRange.addEventListener('input', function (e) { tokenValue.innerText = e.target.value; }); }

    if (themeToggle) {
        themeToggle.addEventListener('change', function () {
            document.body.className = this.checked ? 'light-theme' : 'dark-theme';
        });
    }

    if (inputField) {
        inputField.addEventListener("input", function () {
            this.style.height = "22px";
            this.style.height = (this.scrollHeight - 6) + "px";
        });

        inputField.addEventListener("keydown", function (event) {
            if (event.key === "Enter" && !event.shiftKey) {
                event.preventDefault();
                window.processUserSubmit();
            }
        });
    }
    console.log("Hexan Core Script Pipeline operational.");
});
