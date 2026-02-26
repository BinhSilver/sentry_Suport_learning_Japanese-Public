/**
 * create-lessons.js — FINAL & FULLY FIXED VERSION
 * Supports: Sidebar sync, dynamic fields, create/update/delete lesson
 */

let csrfToken = "";
let currentLessonId = null;
let lessonsCache = [];

// Pagination state
let currentPage = 0;
let totalPages = 0;
let totalLessons = 0;
let pageSize = 9;

// Form state tracking
let formHasChanges = false;
let originalFormData = null;

/* =====================================================
   I18N MESSAGE HELPER
===================================================== */
function getMsg(key) {
    const main = document.querySelector("main");
    if (!main) {
        console.warn(`getMsg: main element not found for key: ${key}`);
        return key;
    }

    // Debug: show all data-msg attributes on main element (only once)
    if (!window._debugMsgShown) {
        window._debugMsgShown = true;
        const allAttrs = Array.from(main.attributes).filter(attr => attr.name.startsWith('data-msg-'));
        console.log('All data-msg attributes on main element:', allAttrs.map(attr => `${attr.name}: ${attr.value}`));
    }

    // Convert key to match Thymeleaf data attribute format
    // lesson.ai.modalTitle -> data-msg-lesson-ai-modal-title
    const msgKey = `data-msg-${key.replace(/\./g, '-').replace(/([A-Z])/g, '-$1').toLowerCase()}`;
    const value = main.getAttribute(msgKey);

    if (!value) {
        console.warn(`getMsg: no value found for key: ${key} (looked for: ${msgKey})`);
        return key;
    }
    return value;
}

function formatMsg(key, ...args) {
    let msg = getMsg(key);
    args.forEach((arg, i) => {
        msg = msg.replace(`{${i}}`, arg);
    });
    return msg;
}

function getFormLabel(type, field) {
    return getMsg(`lesson.form.${type}.${field}`);
}

/* =====================================================
   COMMON FIELD GENERATOR
===================================================== */
function createFormGroup(label, type, name, value = "", rows = null) {
    const div = document.createElement("div");
    div.className = "form-group";

    const lbl = document.createElement("label");
    lbl.className = "form-label";
    lbl.textContent = label;
    div.appendChild(lbl);

    let input;
    if (type === "textarea") {
        input = document.createElement("textarea");
        input.className = "form-textarea";
        if (rows) input.rows = rows;
    } else {
        input = document.createElement("input");
        input.type = type;
        input.className = "form-input";
    }
    input.name = name;
    input.value = value;

    div.appendChild(input);
    return div;
}

/* =====================================================
   DYNAMIC ITEM
===================================================== */
function reindexDynamicItems(listSelector, prefix) {
    const items = document.querySelectorAll(`${listSelector} .dynamic-item`);
    items.forEach((item, i) => {
        item.dataset.index = i;

        item.querySelectorAll("input, textarea").forEach((field) => {
            field.name = field.name.replace(/\[\d+\]/, `[${i}]`);
        });
    });
}

function createGrammarItem(index, g = {}) {
    const item = document.createElement("div");
    item.className = "dynamic-item";
    item.dataset.index = index;

    item.appendChild(createFormGroup(getFormLabel('grammar', 'title'), "text", `grammars[${index}].title`, g.title || ""));
    item.appendChild(createFormGroup(getFormLabel('grammar', 'structure'), "textarea", `grammars[${index}].structure`, g.structure || "", 2));
    item.appendChild(createFormGroup(getFormLabel('grammar', 'meaning'), "text", `grammars[${index}].meaning`, g.meaning || ""));
    item.appendChild(createFormGroup(getFormLabel('grammar', 'usage'), "textarea", `grammars[${index}].usage`, g.usage || "", 2));
    item.appendChild(createFormGroup(getFormLabel('grammar', 'example'), "textarea", `grammars[${index}].example`, g.example || "", 2));

    // AI button removed - only main AI button is used

    const removeBtn = document.createElement("button");
    removeBtn.className = "btn btn-remove-item";
    removeBtn.type = "button";
    removeBtn.textContent = getMsg('remove');
    removeBtn.onclick = () => {
        item.remove();
        reindexDynamicItems("#grammarList", "grammars");
    };

    item.appendChild(removeBtn);
    return item;
}

function createKanjiItem(index, k = {}) {
    const item = document.createElement("div");
    item.className = "dynamic-item";
    item.dataset.index = index;

    item.appendChild(createFormGroup(getFormLabel('kanji', 'character'), "text", `kanjis[${index}].character`, k.character || ""));
    item.appendChild(createFormGroup(getFormLabel('kanji', 'onyomi'), "text", `kanjis[${index}].onyomi`, k.onyomi || ""));
    item.appendChild(createFormGroup(getFormLabel('kanji', 'kunyomi'), "text", `kanjis[${index}].kunyomi`, k.kunyomi || ""));
    item.appendChild(createFormGroup(getFormLabel('grammar', 'meaning'), "text", `kanjis[${index}].meaning`, k.meaning || ""));

    // AI button removed - only main AI button is used

    const removeBtn = document.createElement("button");
    removeBtn.className = "btn btn-remove-item";
    removeBtn.type = "button";
    removeBtn.textContent = getMsg('remove');
    removeBtn.onclick = () => {
        item.remove();
        reindexDynamicItems("#kanjiList", "kanjis");
    };

    item.appendChild(removeBtn);
    return item;
}

function createVocabularyItem(index, v = {}) {
    const item = document.createElement("div");
    item.className = "dynamic-item";
    item.dataset.index = index;

    item.appendChild(createFormGroup(getFormLabel('vocabulary', 'word'), "text", `vocabularies[${index}].word`, v.word || ""));
    item.appendChild(createFormGroup(getFormLabel('grammar', 'meaning'), "text", `vocabularies[${index}].meaning`, v.meaning || ""));
    item.appendChild(createFormGroup(getFormLabel('vocabulary', 'reading'), "text", `vocabularies[${index}].reading`, v.reading || ""));
    item.appendChild(createFormGroup(getFormLabel('grammar', 'example'), "textarea", `vocabularies[${index}].example`, v.example || "", 2));

    // AI button removed - only main AI button is used

    const removeBtn = document.createElement("button");
    removeBtn.className = "btn btn-remove-item";
    removeBtn.type = "button";
    removeBtn.textContent = getMsg('remove');
    removeBtn.onclick = () => {
        item.remove();
        reindexDynamicItems("#vocabularyList", "vocabularies");
    };

    item.appendChild(removeBtn);
    return item;
}

/* PUBLIC ADD FUNCTIONS */
function addGrammarItem() {
    const list = document.getElementById("grammarList");
    list.appendChild(createGrammarItem(list.children.length));
}

function addKanjiItem() {
    const list = document.getElementById("kanjiList");
    list.appendChild(createKanjiItem(list.children.length));
}

function addVocabularyItem() {
    const list = document.getElementById("vocabularyList");
    list.appendChild(createVocabularyItem(list.children.length));
}

/* =====================================================
   SIDEBAR RENDER
===================================================== */
function renderSidebar() {
    console.log('🔵 renderSidebar() called');
    console.log('  lessonsCache type:', typeof lessonsCache);
    console.log('  lessonsCache isArray:', Array.isArray(lessonsCache));
    console.log('  lessonsCache length:', lessonsCache?.length);
    console.log('  lessonsCache data:', lessonsCache);

    const ul = document.getElementById("lessonSidebar");
    console.log('  Sidebar UL element:', ul);
    
    // Save scroll position before clearing
    const scrollTop = ul.scrollTop;
    
    ul.innerHTML = "";

    // ⛔ FIX: Ensure lessonsCache is always an array
    if (!Array.isArray(lessonsCache)) {
        console.error('❌ lessonsCache is not an array:', lessonsCache);
        lessonsCache = [];
        return;
    }

    console.log('  Rendering', lessonsCache.length, 'lessons...');
    let activeElement = null;
    
    lessonsCache.forEach((lesson, i) => {
        console.log(`    Lesson ${i}:`, lesson.lessonID, '-', lesson.title);
        const li = document.createElement("li");
        li.className = "lesson-sidebar-item";
        li.dataset.id = lesson.lessonID;
        li.textContent = `${i + 1}. ${lesson.title || getMsg('untitled')}`;

        if (String(lesson.lessonID) === String(currentLessonId)) {
            li.classList.add("active");
            activeElement = li;
            console.log(`    ✓ Lesson ${i} is active`);
        }

        ul.appendChild(li);
    });
    
    // Restore scroll position or scroll to active element
    if (activeElement) {
        // Scroll to active element smoothly
        setTimeout(() => {
            activeElement.scrollIntoView({ behavior: 'smooth', block: 'nearest' });
        }, 100);
    } else {
        // Restore previous scroll position
        ul.scrollTop = scrollTop;
    }
    
    console.log('✅ renderSidebar() completed\n');
}

function initSidebarEvents() {
    document.getElementById("lessonSidebar").addEventListener("click", (e) => {
        const li = e.target.closest(".lesson-sidebar-item");
        if (!li) return;

        // If clicking on temporary lesson, do nothing (it's already active)
        if (li.classList.contains('temporary')) return;

        const id = li.dataset.id;
        const found = lessonsCache.find((l) => String(l.lessonID) === String(id));
        if (found) {
            // Remove temporary lesson when switching to existing lesson
            const ul = document.getElementById("lessonSidebar");
            const tempLesson = ul.querySelector('.lesson-sidebar-item.temporary');
            if (tempLesson) {
                tempLesson.remove();
            }
            fillForm(found);
        }
    });

    document.getElementById("sidebarAddLessonBtn").addEventListener("click", () => {
        // Check if form has meaningful data
        if (hasFormData()) {
            // Form has data, show confirmation popup
            showSaveBeforeNewPopup();
        } else {
            // Form is empty, just create new lesson
            createNewLesson();
        }
    });
}

/* =====================================================
   FORM STATE TRACKING
===================================================== */
function hasFormData() {
    const form = document.getElementById("lessonForm");
    const titleInput = form.querySelector("input[name='title']");
    const descInput = form.querySelector("textarea[name='description']");
    const videoInput = form.querySelector("input[name='videoUrl']");
    
    // Check if title has content
    if (titleInput && titleInput.value.trim()) {
        return true;
    }
    
    // Check if description has content
    if (descInput && descInput.value.trim()) {
        return true;
    }
    
    // Check if video URL has content
    if (videoInput && videoInput.value.trim()) {
        return true;
    }
    
    // Check if any grammar items have content
    const grammarItems = document.querySelectorAll("#grammarList .dynamic-item");
    for (const item of grammarItems) {
        const inputs = item.querySelectorAll("input, textarea");
        for (const input of inputs) {
            if (input.value.trim()) {
                return true;
            }
        }
    }
    
    // Check if any kanji items have content
    const kanjiItems = document.querySelectorAll("#kanjiList .dynamic-item");
    for (const item of kanjiItems) {
        const inputs = item.querySelectorAll("input, textarea");
        for (const input of inputs) {
            if (input.value.trim()) {
                return true;
            }
        }
    }
    
    // Check if any vocabulary items have content
    const vocabItems = document.querySelectorAll("#vocabularyList .dynamic-item");
    for (const item of vocabItems) {
        const inputs = item.querySelectorAll("input, textarea");
        for (const input of inputs) {
            if (input.value.trim()) {
                return true;
            }
        }
    }
    
    return false;
}

function markFormAsClean() {
    formHasChanges = false;
    originalFormData = captureFormData();
}

function captureFormData() {
    const form = document.getElementById("lessonForm");
    return new FormData(form);
}

/* =====================================================
   SAVE BEFORE NEW LESSON POPUP
===================================================== */
function showSaveBeforeNewPopup() {
    const popup = document.getElementById('saveBeforeNewPopup');
    popup.style.display = 'flex';
}

function hideSaveBeforeNewPopup() {
    const popup = document.getElementById('saveBeforeNewPopup');
    popup.style.display = 'none';
}

async function saveAndCreateNew() {
    hideSaveBeforeNewPopup();
    
    // Save current lesson
    await saveLesson(false);
    
    // Then create new lesson
    createNewLesson();
}

function discardAndCreateNew() {
    hideSaveBeforeNewPopup();
    
    // Just create new lesson without saving
    createNewLesson();
}

function createNewLesson() {
    // Create new form and add temporary card
    newLessonForm();
    addTemporaryLessonToSidebar();
    
    // Scroll to top
    window.scrollTo({ top: 0, behavior: 'smooth' });
}

/* =====================================================
   ADD TEMPORARY LESSON TO SIDEBAR
===================================================== */
function addTemporaryLessonToSidebar() {
    const ul = document.getElementById("lessonSidebar");
    
    // Remove any existing temporary lessons
    const existingTemp = ul.querySelector('.lesson-sidebar-item.temporary');
    if (existingTemp) {
        existingTemp.remove();
    }
    
    // Remove active class from all items
    ul.querySelectorAll('.lesson-sidebar-item').forEach(item => {
        item.classList.remove('active');
    });
    
    // Create temporary lesson card
    const li = document.createElement("li");
    li.className = "lesson-sidebar-item active temporary";
    li.dataset.id = "temp-" + Date.now();
    // Use totalLessons to show correct number (total lessons + 1 for new lesson)
    const lessonNumber = totalLessons + 1;
    li.textContent = `${lessonNumber}. ${getMsg('untitled')}`;
    
    // Add to sidebar at the end
    ul.appendChild(li);
    
    // Scroll to the new lesson
    li.scrollIntoView({ behavior: 'smooth', block: 'nearest' });
}

/* =====================================================
   FORM RESET / FILL
===================================================== */
function resetDynamicFields() {
    document.getElementById("grammarList").innerHTML = "";
    document.getElementById("kanjiList").innerHTML = "";
    document.getElementById("vocabularyList").innerHTML = "";

    addGrammarItem();
    addKanjiItem();
    addVocabularyItem();
}

function newLessonForm() {
    currentLessonId = null;

    const form = document.getElementById("lessonForm");
    form.reset();
    resetDynamicFields();

    document.getElementById("lessonFormTitle").textContent = getMsg('create-lesson');
    document.getElementById("deleteLessonBtn").style.display = "none";

    // Remove active class from all items except temporary
    document.querySelectorAll(".lesson-sidebar-item").forEach((li) => {
        if (!li.classList.contains("temporary")) {
            li.classList.remove("active");
        }
    });
    
    // Mark form as clean
    markFormAsClean();
    
    // Re-initialize collapsible sections after reset
    setTimeout(() => {
        initCollapsibleSections();
    }, 100);
}

function fillForm(lesson) {
    console.log('🔵 fillForm() called');
    console.log('  Lesson data:', lesson);

    currentLessonId = lesson.lessonID;
    console.log('  Set currentLessonId:', currentLessonId);

    const form = document.getElementById("lessonForm");
    console.log('  Form element:', form);

    form.querySelector("input[name='title']").value = lesson.title;
    form.querySelector("textarea[name='description']").value = lesson.description;
    form.querySelector("input[name='videoUrl']").value = lesson.videoUrl;
    document.getElementById("lessonId").value = lesson.lessonID;

    console.log('  Resetting dynamic fields...');
    resetDynamicFields();

    // grammars
    console.log('  Loading grammars:', lesson.grammars?.length || 0);
    const gList = document.getElementById("grammarList");
    gList.innerHTML = "";
    lesson.grammars.forEach((g, i) => gList.appendChild(createGrammarItem(i, g)));

    // kanji
    console.log('  Loading kanjis:', lesson.kanjis?.length || 0);
    const kList = document.getElementById("kanjiList");
    kList.innerHTML = "";
    lesson.kanjis.forEach((k, i) => kList.appendChild(createKanjiItem(i, k)));

    // vocab
    console.log('  Loading vocabularies:', lesson.vocabularies?.length || 0);
    const vList = document.getElementById("vocabularyList");
    vList.innerHTML = "";
    lesson.vocabularies.forEach((v, i) => vList.appendChild(createVocabularyItem(i, v)));

    document.getElementById("lessonFormTitle").textContent = formatMsg('edit-lesson', lesson.title);
    document.getElementById("deleteLessonBtn").style.display = "inline-block";

    console.log('  Calling renderSidebar()...');
    renderSidebar();
    
    // Ensure the active lesson is highlighted and visible in sidebar
    console.log('  Highlighting active lesson in sidebar...');
    setTimeout(() => {
        const ul = document.getElementById("lessonSidebar");
        const activeItem = ul.querySelector('.lesson-sidebar-item.active');
        if (activeItem) {
            console.log('  Found active item, scrolling into view...');
            activeItem.scrollIntoView({ behavior: 'smooth', block: 'nearest' });
        }
    }, 100);
    
    // Re-initialize collapsible sections after content change
    console.log('  Scheduling initCollapsibleSections()...');
    setTimeout(() => {
        initCollapsibleSections();
    }, 100);
    
    // Scroll form to top
    window.scrollTo({ top: 0, behavior: 'smooth' });
    
    // Mark form as clean after loading
    markFormAsClean();
    
    console.log('✅ fillForm() completed\n');
}

/* =====================================================
   COLLECT FORM DATA -> JS OBJECT
===================================================== */
function collectLessonObject() {
    const form = document.getElementById("lessonForm");

    const obj = {
        lessonID: currentLessonId,
        title: form.querySelector("input[name='title']").value,
        description: form.querySelector("textarea[name='description']").value,
        videoUrl: form.querySelector("input[name='videoUrl']").value,
        grammars: [],
        kanjis: [],
        vocabularies: []
    };

    // grammar
    document.querySelectorAll("#grammarList .dynamic-item").forEach((item) => {
        const index = item.dataset.index;
        const title = item.querySelector(`input[name='grammars[${index}].title']`).value;
        if (!title.trim()) return; // Skip if title is empty
        obj.grammars.push({
            title,
            structure: item.querySelector(`textarea[name='grammars[${index}].structure']`).value,
            meaning: item.querySelector(`input[name='grammars[${index}].meaning']`).value,
            usage: item.querySelector(`textarea[name='grammars[${index}].usage']`).value,
            example: item.querySelector(`textarea[name='grammars[${index}].example']`).value,
        });
    });

    // kanji
    document.querySelectorAll("#kanjiList .dynamic-item").forEach((item) => {
        const index = item.dataset.index;
        const ch = item.querySelector(`input[name='kanjis[${index}].character']`).value;
        if (!ch.trim()) return; // Skip if character is empty
        obj.kanjis.push({
            character: ch,
            onyomi: item.querySelector(`input[name='kanjis[${index}].onyomi']`).value,
            kunyomi: item.querySelector(`input[name='kanjis[${index}].kunyomi']`).value,
            meaning: item.querySelector(`input[name='kanjis[${index}].meaning']`).value
        });
    });

    // vocab
    document.querySelectorAll("#vocabularyList .dynamic-item").forEach((item) => {
        const index = item.dataset.index;
        const w = item.querySelector(`input[name='vocabularies[${index}].word']`).value;
        if (!w.trim()) return; // Skip if word is empty
        obj.vocabularies.push({
            word: w,
            meaning: item.querySelector(`input[name='vocabularies[${index}].meaning']`).value,
            reading: item.querySelector(`input[name='vocabularies[${index}].reading']`).value,
            example: item.querySelector(`textarea[name='vocabularies[${index}].example']`).value,
            imagePath: ""
        });
    });

    return obj;
}

/* =====================================================
   VALIDATE LESSON DATA
===================================================== */
function validateLessonData(obj) {
    const errors = [];

    // Check basic fields
    if (!obj.title.trim()) {
        errors.push(getMsg('lesson.validation.titleRequired'));
    }

    // Check grammar items - only validate if item has any data
    obj.grammars.forEach((g, idx) => {
        const hasAnyData = g.title.trim() || g.meaning.trim() || g.structure.trim() || g.usage.trim() || g.example.trim();
        if (hasAnyData) {
            // If item has some data, require key fields
            if (!g.title.trim()) errors.push(formatMsg('lesson.validation.grammarTitleRequired', idx + 1));
            if (!g.meaning.trim()) errors.push(formatMsg('lesson.validation.grammarMeaningRequired', idx + 1));
        }
    });

    // Check kanji items - only validate if item has any data
    obj.kanjis.forEach((k, idx) => {
        const hasAnyData = k.character.trim() || k.meaning.trim() || k.onyomi.trim() || k.kunyomi.trim();
        if (hasAnyData) {
            // If item has some data, require key fields
            if (!k.character.trim()) errors.push(formatMsg('lesson.validation.kanjiCharacterRequired', idx + 1));
            if (!k.meaning.trim()) errors.push(formatMsg('lesson.validation.kanjiMeaningRequired', idx + 1));
        }
    });

    // Check vocabulary items - only validate if item has any data
    obj.vocabularies.forEach((v, idx) => {
        const hasAnyData = v.word.trim() || v.meaning.trim() || v.reading.trim() || v.example.trim();
        if (hasAnyData) {
            // If item has some data, require key fields
            if (!v.word.trim()) errors.push(formatMsg('lesson.validation.vocabWordRequired', idx + 1));
            if (!v.meaning.trim()) errors.push(formatMsg('lesson.validation.vocabMeaningRequired', idx + 1));
        }
    });

    return errors;
}

/* =====================================================
   SAVE (CREATE / UPDATE)
===================================================== */
async function saveLesson(goToQuiz) {
    const form = document.getElementById("lessonForm");
    const courseId = form.dataset.courseId;

    // Validate data before saving
    const lessonObj = collectLessonObject();
    const validationErrors = validateLessonData(lessonObj);

    if (validationErrors.length > 0) {
        showToast(validationErrors.join("\n"), 'error');
        // Highlight first missing field
        const firstError = validationErrors[0];
        if (firstError.includes(getMsg('lesson.validation.titleRequired'))) {
            form.querySelector("input[name='title']").focus();
        }
        return;
    }

    // Check if there's a video file
    const videoFileInput = form.querySelector('input[name="videoFile"]');
    const hasVideoFile = videoFileInput && videoFileInput.files && videoFileInput.files.length > 0;

    console.log('Has video file:', hasVideoFile);
    console.log('Lesson data:', lessonObj);

    let res;
    if (hasVideoFile) {
        // Use FormData if there's a file
        console.log('Using FormData (with video file)');
        const fd = new FormData(form);

        if (currentLessonId) {
            res = await fetch(`/courses/${courseId}/lessons/${currentLessonId}/update-ajax`, {
                method: "POST",
                body: fd
            });
        } else {
            res = await fetch(`/courses/${courseId}/lessons/create-ajax`, {
                method: "POST",
                body: fd
            });
        }
    } else {
        // Use JSON if no file - more reliable for large data
        console.log('Using JSON (no video file)');
        const jsonData = {
            lessonID: currentLessonId,
            title: lessonObj.title,
            description: lessonObj.description,
            videoUrl: lessonObj.videoUrl,
            grammars: lessonObj.grammars,
            kanjis: lessonObj.kanjis,
            vocabularies: lessonObj.vocabularies
        };

        console.log('JSON data:', jsonData);
        console.log('CSRF token:', csrfToken);

        const url = currentLessonId
            ? `/courses/${courseId}/lessons/${currentLessonId}/update-ajax-json`
            : `/courses/${courseId}/lessons/create-ajax-json`;

        console.log('Sending to:', url);

        res = await fetch(url, {
            method: "POST",
            headers: {
                'Content-Type': 'application/json',
                'X-CSRF-TOKEN': csrfToken
            },
            body: JSON.stringify(jsonData)
        });
    }

    console.log('Response status:', res.status);
    console.log('Response ok:', res.ok);

    const json = await res.json();
    console.log('  Create response:', json);
    if (!json.success) {
        console.error('  ❌ Create failed:', json.message || json.error);
        showToast(json.error || json.message, 'error');
        return;
    }

    const savedLessonId = json.lessonId || currentLessonId;
    const wasNewLesson = !currentLessonId;
    
    // Update currentLessonId with the saved lesson ID
    if (savedLessonId) {
        currentLessonId = savedLessonId;
        document.getElementById("lessonId").value = savedLessonId;
    }

    // ⛔ IMPORTANT: Reload lessons list
    // If it was a new lesson, load the last page to show the newly created lesson
    if (wasNewLesson) {
        // First, get total count to calculate last page
        await loadLessons(0); // Load first to get total count
        // Then load last page where new lesson should be
        const lastPage = Math.max(0, totalPages - 1);
        if (lastPage > 0) {
            await loadLessons(lastPage);
        }
    } else {
        // For updates, stay on current page
        await loadLessons(currentPage);
    }

    // Remove temporary lesson card if exists
    const ul = document.getElementById("lessonSidebar");
    const tempLesson = ul.querySelector('.lesson-sidebar-item.temporary');
    if (tempLesson) {
        tempLesson.remove();
    }

    // Mark the saved lesson as active in sidebar
    if (savedLessonId) {
        // Wait a bit for DOM to update
        setTimeout(() => {
            ul.querySelectorAll('.lesson-sidebar-item').forEach(item => {
                item.classList.remove('active');
                if (String(item.dataset.id) === String(savedLessonId)) {
                    item.classList.add('active');
                    // Scroll to the active lesson
                    item.scrollIntoView({ behavior: 'smooth', block: 'nearest' });
                }
            });
        }, 100);
    }

    // Mark form as clean after successful save
    markFormAsClean();
    
    showToast(getMsg('saved-success'), 'success');

    if (goToQuiz) {
        // Get lesson title from form
        const lessonTitleInput = form.querySelector('input[name="title"]');
        const lessonTitle = lessonTitleInput ? lessonTitleInput.value : (json.lessonTitle || 'Lesson');
        // Show quiz form instead of redirecting
        showQuizForm(savedLessonId, lessonTitle);
    } else if (wasNewLesson) {
        // If it was a new lesson, keep the form with the saved data
        // Update form title to show it's now editing
        const titleInput = form.querySelector('input[name="title"]');
        if (titleInput && titleInput.value) {
            document.getElementById("lessonFormTitle").textContent = formatMsg('edit-lesson', titleInput.value);
        }
        // Show delete button now that lesson is saved
        document.getElementById("deleteLessonBtn").style.display = "inline-block";
        // Scroll to top smoothly
        window.scrollTo({ top: 0, behavior: 'smooth' });
    }
}

/* =====================================================
   DELETE
===================================================== */
async function deleteLesson() {
    if (!currentLessonId) {
        showToast(getMsg('no-lesson'), 'error');
        return;
    }

    if (!confirm(getMsg('confirm-delete'))) {
        return;
    }

    const form = document.getElementById("lessonForm");
    const courseId = form.dataset.courseId;

    try {
        const res = await fetch(`/courses/${courseId}/lessons/${currentLessonId}/delete`, {
            method: "DELETE",
            headers: {
                "X-CSRF-TOKEN": csrfToken,
                "Content-Type": "application/json"
            }
        });

        const json = await res.json();

        if (!json.success) {
            showToast(json.message || "Delete failed", 'error');
            return;
        }

        showToast(getMsg('delete-success'), 'success');

        // Reload lessons list
        await loadLessons();

        // Show first lesson or new form
        if (lessonsCache.length > 0) {
            fillForm(lessonsCache[0]);
        } else {
            newLessonForm();
        }

    } catch (error) {
        console.error('Delete error:', error);
        showToast(getMsg('delete-failed'), 'error');
    }
}

/* =====================================================
   LOAD LESSONS WITH PAGINATION
===================================================== */
async function loadLessons(page = 0) {
    console.log('🔵 loadLessons() called with page:', page);
    try {
        const main = document.querySelector("main");
        console.log('  Main element:', main);

        const courseId = main?.dataset.courseId;
        console.log('  Course ID:', courseId);

        if (!courseId) {
            throw new Error('Course ID not found in main element');
        }

        const url = `/courses/${courseId}/lessons/list?page=${page}&size=${pageSize}`;
        console.log('  Fetching from:', url);

        const res = await fetch(url);
        console.log('  Response status:', res.status);
        console.log('  Response ok:', res.ok);

        const data = await res.json();
        console.log('  Response data type:', typeof data);
        console.log('  Response data:', data);

        if (!res.ok) {
            const errorMsg = data?.message || data?.error || `HTTP error! status: ${res.status}`;
            console.error('  ❌ API error:', errorMsg);
            lessonsCache = [];
            showToast(errorMsg, 'error');
            updatePaginationUI();
            return;
        }

        // Handle paginated response
        if (data && data.lessons && Array.isArray(data.lessons)) {
            console.log('  ✓ Data has lessons array, length:', data.lessons.length);
            lessonsCache = data.lessons;
            currentPage = data.currentPage || 0;
            totalPages = data.totalPages || 1;
            totalLessons = data.totalLessons || 0;

            console.log('  Pagination info:');
            console.log('    Current page:', currentPage);
            console.log('    Total pages:', totalPages);
            console.log('    Total lessons:', totalLessons);
        } else if (data && data.error) {
            console.error('  ❌ API returned error:', data.message || data.error);
            lessonsCache = [];
            showToast(data.message || 'Failed to load lessons', 'error');
        } else {
            console.error('  ❌ API returned unexpected data format:', data);
            lessonsCache = [];
            showToast(getMsg('load-failed'), 'error');
        }

        console.log('  Calling renderSidebar()...');
        renderSidebar();
        console.log('  Calling updatePaginationUI()...');
        updatePaginationUI();
        console.log('✅ loadLessons() completed\n');
    } catch (error) {
        console.error('❌ Error loading lessons:', error);
        console.error('  Error stack:', error.stack);
        lessonsCache = [];
        showToast(getMsg('load-failed'), 'error');
        updatePaginationUI();
    }
}

/* =====================================================
   PAGINATION UI UPDATE
===================================================== */
function updatePaginationUI() {
    const paginationControls = document.getElementById('paginationControls');
    const paginationFirst = document.getElementById('paginationFirst');
    const paginationPrev = document.getElementById('paginationPrev');
    const paginationNext = document.getElementById('paginationNext');
    const paginationLast = document.getElementById('paginationLast');
    const paginationCurrentPage = document.getElementById('paginationCurrentPage');
    const paginationTotalPages = document.getElementById('paginationTotalPages');
    const paginationStart = document.getElementById('paginationStart');
    const paginationEnd = document.getElementById('paginationEnd');
    const paginationTotal = document.getElementById('paginationTotal');

    if (!paginationControls) return;

    // Show/hide pagination based on total lessons
    if (totalLessons > pageSize) {
        paginationControls.style.display = 'block';
    } else {
        paginationControls.style.display = 'none';
        return;
    }

    // Update page numbers
    paginationCurrentPage.textContent = currentPage + 1;
    paginationTotalPages.textContent = totalPages;

    // Update showing info
    const start = currentPage * pageSize + 1;
    const end = Math.min((currentPage + 1) * pageSize, totalLessons);
    paginationStart.textContent = start;
    paginationEnd.textContent = end;
    paginationTotal.textContent = totalLessons;

    // Enable/disable buttons
    paginationFirst.disabled = currentPage === 0;
    paginationPrev.disabled = currentPage === 0;
    paginationNext.disabled = currentPage >= totalPages - 1;
    paginationLast.disabled = currentPage >= totalPages - 1;
}

/* =====================================================
   PAGINATION EVENT HANDLERS
===================================================== */
function initPaginationEvents() {
    const paginationFirst = document.getElementById('paginationFirst');
    const paginationPrev = document.getElementById('paginationPrev');
    const paginationNext = document.getElementById('paginationNext');
    const paginationLast = document.getElementById('paginationLast');

    if (paginationFirst) {
        paginationFirst.addEventListener('click', () => {
            if (currentPage > 0) {
                loadLessons(0);
            }
        });
    }

    if (paginationPrev) {
        paginationPrev.addEventListener('click', () => {
            if (currentPage > 0) {
                loadLessons(currentPage - 1);
            }
        });
    }

    if (paginationNext) {
        paginationNext.addEventListener('click', () => {
            if (currentPage < totalPages - 1) {
                loadLessons(currentPage + 1);
            }
        });
    }

    if (paginationLast) {
        paginationLast.addEventListener('click', () => {
            if (currentPage < totalPages - 1) {
                loadLessons(totalPages - 1);
            }
        });
    }
}

/* =====================================================
   TOAST NOTIFICATION
===================================================== */
function showToast(message, type = 'success') {
    const toast = document.createElement('div');
    toast.className = `toast toast-${type}`;
    toast.innerHTML = `
        <div class="toast-icon">${type === 'success' ? '✓' : '✕'}</div>
        <div class="toast-message">${message}</div>
    `;

    document.body.appendChild(toast);

    setTimeout(() => toast.classList.add('show'), 100);

    setTimeout(() => {
        toast.classList.remove('show');
        setTimeout(() => toast.remove(), 300);
    }, 3000);
}

/* =====================================================
   COLLAPSIBLE SECTIONS
===================================================== */
function initCollapsibleSections() {
    // Wrap existing sections with collapsible structure
    const sections = document.querySelectorAll('.form-section');

    sections.forEach(section => {
        // Skip if already initialized
        if (section.querySelector('.form-section-header')) return;

        const title = section.querySelector('.form-section-title');
        if (!title) return;

        // Create header wrapper
        const header = document.createElement('div');
        header.className = 'form-section-header';

        // Create toggle button
        const toggle = document.createElement('button');
        toggle.className = 'collapse-toggle';
        toggle.type = 'button';
        toggle.innerHTML = '▼';
        toggle.setAttribute('aria-label', 'Toggle section');

        // Move title into header
        header.appendChild(title);
        header.appendChild(toggle);

        // Wrap content
        const content = document.createElement('div');
        content.className = 'form-section-content';

        // Move all children except title into content
        while (section.firstChild && section.firstChild !== title) {
            content.appendChild(section.firstChild);
        }
        while (section.firstChild) {
            content.appendChild(section.firstChild);
        }

        // Rebuild structure
        section.appendChild(header);
        section.appendChild(content);

        // Add click handler
        header.addEventListener('click', (e) => {
            e.preventDefault();
            toggleSection(content, toggle);
        });
    });

    // Add collapse all / expand all button if not exists
    addCollapseAllButton();
}

function toggleSection(content, toggle) {
    const isCollapsed = content.classList.contains('collapsed');

    if (isCollapsed) {
        content.classList.remove('collapsed');
        toggle.classList.remove('collapsed');
        toggle.innerHTML = '▼';
    } else {
        content.classList.add('collapsed');
        toggle.classList.add('collapsed');
        toggle.innerHTML = '▲';
    }
}

function addCollapseAllButton() {
    // Check if button already exists
    if (document.getElementById('collapseAllBtn')) return;

    const editorActions = document.querySelector('.editor-actions');
    if (!editorActions) return;

    const collapseBtn = document.createElement('button');
    collapseBtn.id = 'collapseAllBtn';
    collapseBtn.type = 'button';
    collapseBtn.className = 'btn btn-collapse-all';
    collapseBtn.innerHTML = getMsg('collapse-all');

    collapseBtn.addEventListener('click', (e) => {
        e.preventDefault();
        toggleAllSections();
    });

    // Insert before the delete button
    const deleteBtn = document.getElementById('deleteLessonBtn');
    if (deleteBtn) {
        editorActions.insertBefore(collapseBtn, deleteBtn);
    } else {
        editorActions.appendChild(collapseBtn);
    }
}

function toggleAllSections() {
    const contents = document.querySelectorAll('.form-section-content');
    const toggles = document.querySelectorAll('.collapse-toggle');
    const collapseBtn = document.getElementById('collapseAllBtn');

    // Check if any section is expanded
    const anyExpanded = Array.from(contents).some(c => !c.classList.contains('collapsed'));

    if (anyExpanded) {
        // Collapse all
        contents.forEach(c => c.classList.add('collapsed'));
        toggles.forEach(t => {
            t.classList.add('collapsed');
            t.innerHTML = '▲';
        });
        collapseBtn.innerHTML = getMsg('expand-all');
    } else {
        // Expand all
        contents.forEach(c => c.classList.remove('collapsed'));
        toggles.forEach(t => {
            t.classList.remove('collapsed');
            t.innerHTML = '▼';
        });
        collapseBtn.innerHTML = getMsg('collapse-all');
    }
}

/* =====================================================
   INIT
===================================================== */
document.addEventListener("DOMContentLoaded", () => {
    console.log('🟢 ========================================');
    console.log('🟢 DOMContentLoaded - Initializing...');
    console.log('🟢 ========================================');

    const csrf = document.querySelector("input[name='_csrf']");
    console.log('  CSRF token element:', csrf);
    if (csrf) {
        csrfToken = csrf.value;
        console.log('  CSRF token value:', csrfToken);
    }

    // ⛔ FIX: Check if main element exists
    const main = document.querySelector("main");
    console.log('  Main element:', main);
    console.log('  Main dataset:', main?.dataset);
    console.log('  Course ID:', main?.dataset.courseId);

    if (!main || !main.dataset.courseId) {
        console.error('❌ Main element or courseId not found!');
        showToast(getMsg('page-error'), 'error');
        return;
    }

    console.log('  Calling resetDynamicFields()...');
    resetDynamicFields();

    console.log('  Calling initSidebarEvents()...');
    initSidebarEvents();

    console.log('  Calling initPaginationEvents()...');
    initPaginationEvents();
    
    // Add event listener to update temporary lesson title when user types
    console.log('  Adding title input event listener...');
    const titleInput = document.querySelector('input[name="title"]');
    if (titleInput) {
        titleInput.addEventListener('input', (e) => {
            const tempLesson = document.querySelector('.lesson-sidebar-item.temporary');
            if (tempLesson) {
                const newTitle = e.target.value.trim() || getMsg('untitled');
                // Use totalLessons to show correct number
                const lessonNumber = totalLessons + 1;
                tempLesson.textContent = `${lessonNumber}. ${newTitle}`;
            }
        });
    }
    
    // Initialize collapsible sections after a short delay to ensure DOM is ready
    console.log('  Scheduling initCollapsibleSections()...');
    setTimeout(() => {
        initCollapsibleSections();
    }, 100);

    const saveQuizBtn = document.getElementById("saveAndCreateQuizBtn");
    const deleteBtn = document.getElementById("deleteLessonBtn");

    console.log('  Button elements:');
    console.log('    Save & Quiz:', saveQuizBtn);
    console.log('    Delete:', deleteBtn);

    if (saveQuizBtn) saveQuizBtn.onclick = () => saveLesson(true);
    if (deleteBtn) deleteBtn.onclick = deleteLesson;

    console.log('  Calling loadLessons()...');
    loadLessons(0).then(() => {
        // Check if form already has a lesson loaded (editing mode)
        const lessonIdField = document.getElementById('lessonId');
        const titleInput = document.querySelector('input[name="title"]');
        
        if (lessonIdField && lessonIdField.value) {
            // Form is in edit mode, find and highlight the lesson in sidebar
            console.log('  Form is in edit mode, lessonId:', lessonIdField.value);
            currentLessonId = lessonIdField.value;
            
            // Find the lesson in cache and mark it as active
            const lesson = lessonsCache.find(l => String(l.lessonID) === String(currentLessonId));
            if (lesson) {
                console.log('  Found lesson in cache, marking as active');
                renderSidebar(); // This will mark the lesson as active
                
                // Update form title
                if (titleInput && titleInput.value) {
                    document.getElementById("lessonFormTitle").textContent = formatMsg('edit-lesson', titleInput.value);
                }
                // Show delete button
                document.getElementById("deleteLessonBtn").style.display = "inline-block";
            } else {
                console.log('  Lesson not found in current page, might be on another page');
                // TODO: Could search other pages or just show temporary card
                addTemporaryLessonToSidebar();
            }
        } else {
            // Form is empty (create mode), add temporary card
            console.log('  Form is empty, adding initial temporary card...');
            addTemporaryLessonToSidebar();
        }
    });
    
    // Initialize Save Before New popup event listeners
    console.log('  Initializing Save Before New popup...');
    const confirmSaveBeforeNewBtn = document.getElementById('confirmSaveBeforeNewBtn');
    const discardAndNewBtn = document.getElementById('discardAndNewBtn');
    const cancelNewBtn = document.getElementById('cancelNewBtn');
    
    if (confirmSaveBeforeNewBtn) {
        confirmSaveBeforeNewBtn.addEventListener('click', saveAndCreateNew);
    }
    
    if (discardAndNewBtn) {
        discardAndNewBtn.addEventListener('click', discardAndCreateNew);
    }
    
    if (cancelNewBtn) {
        cancelNewBtn.addEventListener('click', hideSaveBeforeNewPopup);
    }
    
    // Close popup when clicking outside
    const saveBeforeNewPopup = document.getElementById('saveBeforeNewPopup');
    if (saveBeforeNewPopup) {
        saveBeforeNewPopup.addEventListener('click', (e) => {
            if (e.target === saveBeforeNewPopup) {
                hideSaveBeforeNewPopup();
            }
        });
    }
    
    console.log('✅ Initialization completed');
    console.log('========================================\n');
});

/* =====================================================
   QUIZ FORM MANAGEMENT
===================================================== */
async function showQuizForm(lessonId, lessonTitle) {
    // Get course ID from form
    const form = document.getElementById("lessonForm");
    const courseId = form ? form.dataset.courseId : null;
    
    if (!courseId) {
        console.error('Course ID not found');
        showToast('Không tìm thấy Course ID', 'error');
        return;
    }
    
    // Kiểm tra xem lesson đã có quiz chưa
    try {
        const response = await fetch(`/api/quiz/lesson/${lessonId}`, {
            method: 'GET',
            credentials: 'include'
        });
        
        const data = await response.json();
        
        if (data.success && data.data && data.data.length > 0) {
            // Lesson đã có quiz, redirect đến trang edit quiz với editQuizId
            // KHÔNG clear draft ở đây - để user có thể restore draft khi vào edit quiz
            const quizId = data.data[0].quizId;
            window.location.href = `/courses/${courseId}/lessons/${lessonId}/quiz/create?editQuizId=${quizId}`;
        } else {
            // Lesson chưa có quiz, redirect đến create quiz
            window.location.href = `/courses/${courseId}/lessons/${lessonId}/quiz/create`;
        }
    } catch (error) {
        console.error('Error checking quiz:', error);
        // Nếu có lỗi, mặc định redirect đến create quiz
        window.location.href = `/courses/${courseId}/lessons/${lessonId}/quiz/create`;
    }
}

function hideQuizForm() {
    // No longer needed - quiz form is on separate page
    // This function is kept for backward compatibility
}

/* =====================================================
   AI MODAL FUNCTIONS
===================================================== */
function openAIModal(type = null, index = null) {
    // ✅ Kiểm tra premium trước khi mở modal
    const isPremium = window.isPremium !== undefined ? window.isPremium : false;
    const showUpgrade = window.showUpgrade !== undefined ? window.showUpgrade : true;
    
    if (!isPremium || showUpgrade) {
        // Hiển thị popup premium upgrade
        if (window.PremiumPopup && window.PremiumPopup.show) {
            window.PremiumPopup.show();
        } else {
            // Fallback nếu premium-popup.js chưa load
            const popup = document.getElementById('premiumUpgradePopup');
            if (popup) {
                popup.style.display = 'flex';
            } else {
                alert('Premium subscription required for AI lesson generation feature. Please upgrade to premium to use this feature.');
            }
        }
        return;
    }

    // Create modal if not exists
    let modal = document.getElementById('aiModal');
    if (!modal) {
        modal = createAIModal();
        document.body.appendChild(modal);
    }

    // Set modal data
    modal.dataset.type = type;
    modal.dataset.index = index;

    // Show modal
    modal.classList.remove('hidden');
    modal.style.display = 'flex';

    // Focus on textarea
    setTimeout(() => {
        modal.querySelector('textarea').focus();
    }, 100);
}

// Global variable for AI messages
let aiMessages = null;

function createAIModal() {
    const modal = document.createElement('div');
    modal.id = 'aiModal';
    modal.className = 'popup-overlay hidden';

    // Get all AI modal messages
    aiMessages = {
        modalTitle: getMsg('lesson.ai.modalTitle'),
        contentType: getMsg('lesson.ai.contentType'),
        allContent: getMsg('lesson.ai.allContent'),
        grammarOnly: getMsg('lesson.ai.grammarOnly'),
        kanjiOnly: getMsg('lesson.ai.kanjiOnly'),
        vocabOnly: getMsg('lesson.ai.vocabOnly'),
        level: getMsg('lesson.ai.level'),
        allLevels: getMsg('lesson.ai.allLevels'),
        inputMode: getMsg('lesson.ai.inputMode'),
        inputModeText: getMsg('lesson.ai.inputModeText'),
        inputModeTextbook: getMsg('lesson.ai.inputModeTextbook'),
        japaneseText: getMsg('lesson.ai.japaneseText'),
        japaneseTextPlaceholder: getMsg('lesson.ai.japaneseTextPlaceholder'),
        textbookLesson: getMsg('lesson.ai.textbookLesson'),
        textbookLessonPlaceholder: getMsg('lesson.ai.textbookLessonPlaceholder'),
        missingLessonName: getMsg('lesson.ai.missingLessonName'),
        multipleLessons: getMsg('lesson.ai.multipleLessons'),
        invalidLessonFormat: getMsg('lesson.ai.invalidLessonFormat'),
        cancel: getMsg('lesson.ai.cancel'),
        generate: getMsg('lesson.ai.generate')
    };

    // Debug: check if messages are loaded
    console.log('AI Modal messages:', aiMessages);

    modal.innerHTML = `
        <div class="popup-box" style="width: 100%; max-width: none;">
            <h3 class="popup-title" style="color: #ff7da8; margin-bottom: 1rem;">${aiMessages.modalTitle}</h3>

            <div class="form-group" style="margin-bottom: 1rem;">
                <label class="form-label" style="color: #ff7da8;">${aiMessages.inputMode}</label>
                <div style="display: flex; gap: 1rem; margin-top: 0.5rem;">
                    <label style="display: flex; align-items: center; cursor: pointer;">
                        <input type="radio" name="aiInputMode" value="text" checked style="margin-right: 0.5rem;">
                        ${aiMessages.inputModeText}
                    </label>
                    <label style="display: flex; align-items: center; cursor: pointer;">
                        <input type="radio" name="aiInputMode" value="textbook" style="margin-right: 0.5rem;">
                        ${aiMessages.inputModeTextbook}
                    </label>
                </div>
            </div>

            <div class="form-group" style="margin-bottom: 1rem;">
                <label class="form-label" style="color: #ff7da8;">${aiMessages.contentType}</label>
                <select id="aiContentType" class="form-input" style="width: 100%;">
                    <option value="all">${aiMessages.allContent}</option>
                    <option value="grammar">${aiMessages.grammarOnly}</option>
                    <option value="kanji">${aiMessages.kanjiOnly}</option>
                    <option value="vocabulary">${aiMessages.vocabOnly}</option>
                </select>
            </div>

            <div class="form-group" style="margin-bottom: 1rem;">
                <label class="form-label" style="color: #ff7da8;">${aiMessages.level}</label>
                <select id="aiLevel" class="form-input" style="width: 100%;">
                    <option value="">${aiMessages.allLevels}</option>
                    <option value="N5">N5</option>
                    <option value="N4">N4</option>
                    <option value="N3">N3</option>
                    <option value="N2">N2</option>
                    <option value="N1">N1</option>
                </select>
            </div>

            <div class="form-group" style="margin-bottom: 1rem; display: none;" id="textbookLessonGroup">
                <label class="form-label" style="color: #ff7da8;">${aiMessages.textbookLesson}</label>
                <input
                    type="text"
                    id="aiTextbookLesson"
                    class="form-input"
                    placeholder="${aiMessages.textbookLessonPlaceholder}"
                    style="width: 100%;"
                />
            </div>

            <div class="form-group" style="margin-bottom: 1rem;" id="japaneseTextGroup">
                <label class="form-label" style="color: #ff7da8;">${aiMessages.japaneseText}</label>
                <textarea
                    id="aiInputText"
                    class="form-textarea"
                    rows="4"
                    placeholder="${aiMessages.japaneseTextPlaceholder}"
                    style="width: 100%; resize: vertical;"
                ></textarea>
            </div>

            <div class="popup-actions" style="justify-content: flex-end; gap: 0.75rem;">
                <button id="aiCancelBtn" class="btn btn-secondary">${aiMessages.cancel}</button>
                <button id="aiGenerateBtn" class="btn btn-primary">${aiMessages.generate}</button>
            </div>
        </div>
    `;

    // Add event listeners
    modal.querySelector('#aiCancelBtn').onclick = () => closeAIModal();
    modal.querySelector('#aiGenerateBtn').onclick = () => generateAIContent();

    // Handle input mode change
    const inputModeRadios = modal.querySelectorAll('input[name="aiInputMode"]');
    inputModeRadios.forEach(radio => {
        radio.onchange = (e) => {
            const isTextbookMode = e.target.value === 'textbook';
            const textbookGroup = modal.querySelector('#textbookLessonGroup');
            const textGroup = modal.querySelector('#japaneseTextGroup');

            if (isTextbookMode) {
                textbookGroup.style.display = 'block';
                textGroup.style.display = 'none';
            } else {
                textbookGroup.style.display = 'none';
                textGroup.style.display = 'block';
            }
        };
    });

    // Close on overlay click
    modal.onclick = (e) => {
        if (e.target === modal) closeAIModal();
    };

    return modal;
}

function closeAIModal() {
    const modal = document.getElementById('aiModal');
    if (modal) {
        modal.classList.add('hidden');
        modal.style.display = 'none';
        // Clear input
        modal.querySelector('#aiInputText').value = '';
        modal.querySelector('#aiLevel').value = '';
        modal.querySelector('#aiContentType').value = 'all';
        modal.querySelector('#aiTextbookLesson').value = '';
        // Reset input mode to text
        const textRadio = modal.querySelector('input[name="aiInputMode"][value="text"]');
        if (textRadio) {
            textRadio.checked = true;
            // Trigger change event to update UI
            textRadio.dispatchEvent(new Event('change'));
        }
    }
}

async function generateAIContent() {
    const modal = document.getElementById('aiModal');
    const contentType = modal.querySelector('#aiContentType').value;
    const inputMode = modal.querySelector('input[name="aiInputMode"]:checked').value;
    const text = modal.querySelector('#aiInputText').value.trim();
    const level = modal.querySelector('#aiLevel').value;
    const textbookLesson = modal.querySelector('#aiTextbookLesson').value.trim();

    if (inputMode === 'textbook') {
        // Validate textbook lesson input
        if (!textbookLesson) {
            showToast(getMsg('lesson.ai.missingLessonName'), 'error');
            return;
        }

        // Check if multiple lessons are entered (contains comma)
        if (textbookLesson.includes(',')) {
            showToast(getMsg('lesson.ai.multipleLessons'), 'error');
            return;
        }

        // Check if lesson name contains a number (lesson/chapter identifier)
        const hasNumber = /\d+/.test(textbookLesson);
        if (!hasNumber) {
            showToast(aiMessages.invalidLessonFormat, 'error');
            return;
        }

        // Additional check: if too many words without clear lesson structure, might be multiple lessons
        const words = textbookLesson.split(/\s+/);
        const numberCount = (textbookLesson.match(/\d+/g) || []).length;
        if (words.length > 5 && numberCount > 1) {
            showToast(getMsg('lesson.ai.multipleLessons'), 'error');
            return;
        }
    } else {
        // Validate Japanese text input
        if (!text) {
            showToast(getMsg('lesson.ai.enterText'), 'error');
            return;
        }
    }

    // Show loading
    const generateBtn = modal.querySelector('#aiGenerateBtn');
    const originalText = generateBtn.textContent;
    generateBtn.textContent = getMsg('lesson.ai.generating');
    generateBtn.disabled = true;

    try {
        // Get current language from URL parameter or detect from page content
        const urlParams = new URLSearchParams(window.location.search);
        let currentLang = urlParams.get('lang');

        // If no lang parameter, try to detect from page content
        if (!currentLang) {
            // Check if page contains Vietnamese text to detect language
            const vietnameseIndicators = ['Nhập văn bản tiếng Nhật', 'Tạo với AI', 'Trình tạo nội dung AI'];
            const pageText = document.body.textContent || '';
            const hasVietnamese = vietnameseIndicators.some(indicator => pageText.includes(indicator));
            currentLang = hasVietnamese ? 'vi' : 'en';
        }

        console.log('🔍 Detected language:', currentLang);

        // Prepare data based on input mode
        const requestData = {
            type: contentType,
            level: level || 'all',
            inputMode: inputMode,
            language: currentLang
        };

        if (inputMode === 'textbook') {
            requestData.textbookLesson = textbookLesson;
        } else {
            requestData.text = text;
        }

        if (contentType === 'all') {
            // Generate all content types
            await generateAllContent(requestData);
        } else {
            // Generate specific content type
            const response = await fetch('/api/ai/generate-content', {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/json',
                    'X-CSRF-TOKEN': csrfToken
                },
                credentials: 'include', // Cần thiết để gửi JWT cookie trong STATELESS mode
                body: JSON.stringify(requestData)
            });

            const data = await response.json();

            // ✅ Xử lý lỗi premium (403)
            if (response.status === 403 || (data.error && data.error.includes('Premium'))) {
                closeAIModal();
                if (window.PremiumPopup && window.PremiumPopup.show) {
                    window.PremiumPopup.show();
                } else {
                    const popup = document.getElementById('premiumUpgradePopup');
                    if (popup) {
                        popup.style.display = 'flex';
                    } else {
                        showToast(data.error || 'Premium subscription required for AI lesson generation feature. Please upgrade to premium to use this feature.', 'error');
                    }
                }
                return;
            }

            if (data.success) {
                // Parse the response if it's a string
                let contentData = data.response;
                if (typeof contentData === 'string') {
                    try {
                        // Extract JSON from response - find the JSON within the text
                        const jsonMatch = contentData.match(/\{[\s\S]*\}/);
                        if (jsonMatch) {
                            let jsonString = jsonMatch[0];
                            // Simple fix for unescaped quotes in JSON
                            // Replace all quotes inside string values (but not the bounding quotes)
                            const lines = jsonString.split('\n');
                            const fixedLines = lines.map(line => {
                                if (line.includes('": "')) {
                                    // This is a string value line
                                    const colonIndex = line.indexOf('": "');
                                    if (colonIndex !== -1) {
                                        const before = line.substring(0, colonIndex + 4); // includes '": "'
                                        const content = line.substring(colonIndex + 4, line.lastIndexOf('"'));
                                        const after = line.substring(line.lastIndexOf('"'));
                                        const escapedContent = content.replace(/"/g, '\\"');
                                        return before + escapedContent + after;
                                    }
                                }
                                return line;
                            });
                            jsonString = fixedLines.join('\n');
                            contentData = JSON.parse(jsonString);
                        } else {
                            console.error(`No JSON found in response for ${contentType}:`, contentData);
                            throw new Error('Invalid response format from AI');
                        }
                    } catch (parseError) {
                        console.error(`Failed to parse JSON for ${contentType}:`, parseError);
                        console.error('Raw content:', data.response);
                        throw new Error('Invalid response format from AI');
                    }
                }

                // Extract items array from the new response format with count/note
                let contentArray = [];
                if (contentData && contentData.items && Array.isArray(contentData.items)) {
                    contentArray = contentData.items; // AI returned structured response with items array
                    // Log count and note if available
                    if (contentData.count !== undefined) {
                        console.log(`${contentType} count:`, contentData.count);
                    }
                    if (contentData.note) {
                        console.log(`${contentType} note:`, contentData.note);
                    }
                } else if (Array.isArray(contentData)) {
                    contentArray = contentData; // Direct array (fallback)
                } else {
                    // If single object, wrap in array (fallback)
                    contentArray = [contentData];
                }

                // Create items for each content
                contentArray.forEach(content => {
                    console.log(`Processing ${contentType} content:`, content);
                    const index = addNewItem(contentType);
                    fillFormWithAIContent(contentType, index, content);
                });
            } else {
                throw new Error(data.error || 'Failed to generate content');
            }
        }

        closeAIModal();
        showToast(getMsg('lesson.ai.contentGenerated'), 'success');

    } catch (error) {
        console.error('AI generation error:', error);
        showToast(error.message || getMsg('lesson.ai.generationError'), 'error');
    } finally {
        generateBtn.textContent = originalText;
        generateBtn.disabled = false;
    }
}

async function generateAllContent(requestData) {
    const contentTypes = ['grammar', 'kanji', 'vocabulary'];

    for (const type of contentTypes) {
        try {
            const typeRequestData = { ...requestData, type: type };
            const response = await fetch('/api/ai/generate-content', {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/json',
                    'X-CSRF-TOKEN': csrfToken
                },
                credentials: 'include', // Cần thiết để gửi JWT cookie trong STATELESS mode
                body: JSON.stringify(typeRequestData)
            });

            const data = await response.json();
            
            // ✅ Xử lý lỗi premium (403)
            if (response.status === 403 || (data.error && data.error.includes('Premium'))) {
                // Skip this type and continue with others
                console.warn(`Premium required for ${type} generation`);
                continue;
            }
            
            if (data.success) {
                // Parse the response if it's a string
                let contentData = data.response;
                if (typeof contentData === 'string') {
                    try {
                        // Extract JSON from response - find the JSON within the text
                        const jsonMatch = contentData.match(/\{[\s\S]*\}/);
                        if (jsonMatch) {
                            let jsonString = jsonMatch[0];
                            // Simple fix for unescaped quotes in JSON
                            // Replace all quotes inside string values (but not the bounding quotes)
                            const lines = jsonString.split('\n');
                            const fixedLines = lines.map(line => {
                                if (line.includes('": "')) {
                                    // This is a string value line
                                    const colonIndex = line.indexOf('": "');
                                    if (colonIndex !== -1) {
                                        const before = line.substring(0, colonIndex + 4); // includes '": "'
                                        const content = line.substring(colonIndex + 4, line.lastIndexOf('"'));
                                        const after = line.substring(line.lastIndexOf('"'));
                                        const escapedContent = content.replace(/"/g, '\\"');
                                        return before + escapedContent + after;
                                    }
                                }
                                return line;
                            });
                            jsonString = fixedLines.join('\n');
                            contentData = JSON.parse(jsonString);
                        } else {
                            console.error(`No JSON found in response for ${type}:`, contentData);
                            continue; // Skip this type
                        }
                    } catch (parseError) {
                        console.error(`Failed to parse JSON for ${type}:`, parseError);
                        console.error('Raw content:', data.response);
                        continue; // Skip this type
                    }
                }

                // Extract items array from the new response format with count/note
                let contentArray = [];
                if (contentData && contentData.items && Array.isArray(contentData.items)) {
                    contentArray = contentData.items; // AI returned structured response with items array
                    // Log count and note if available
                    if (contentData.count !== undefined) {
                        console.log(`${type} count:`, contentData.count);
                    }
                    if (contentData.note) {
                        console.log(`${type} note:`, contentData.note);
                    }
                } else if (Array.isArray(contentData)) {
                    contentArray = contentData; // Direct array (fallback)
                } else {
                    // If single object, wrap in array (fallback)
                    contentArray = [contentData];
                }

                // Create items for each content in the array
                contentArray.forEach(content => {
                    console.log(`Processing ${type} content:`, content);
                    const index = addNewItem(type);
                    fillFormWithAIContent(type, index, content);
                });
            }
        } catch (error) {
            console.error(`Failed to generate ${type}:`, error);
        }
    }
}

function addNewItem(type) {
    let listId, addFunction;
    if (type === 'grammar') {
        listId = 'grammarList';
        addFunction = addGrammarItem;
    } else if (type === 'kanji') {
        listId = 'kanjiList';
        addFunction = addKanjiItem;
    } else if (type === 'vocabulary') {
        listId = 'vocabularyList';
        addFunction = addVocabularyItem;
    }

    const list = document.getElementById(listId);
    addFunction();
    return list.children.length - 1; // Return the index of the newly added item
}

function createMultipleVariations(content, type) {
    // Create 2-3 variations of the content
    const variations = [content]; // Always include original

    if (type === 'vocabulary') {
        // For vocabulary, create additional items with modified examples
        if (variations.length < 3) {
            const variation2 = { ...content };
            variation2.example = variation2.example ? variation2.example + " (variation)" : "Example sentence.";
            variations.push(variation2);
        }
        if (variations.length < 3) {
            const variation3 = { ...content };
            variation3.meaning = variation3.meaning ? variation3.meaning + " (synonym)" : "Meaning";
            variations.push(variation3);
        }
    } else if (type === 'grammar') {
        // For grammar, create additional items with different examples
        if (variations.length < 3) {
            const variation2 = { ...content };
            variation2.example = variation2.example ? "Alternative: " + variation2.example : "Another example.";
            variations.push(variation2);
        }
    } else if (type === 'kanji') {
        // For kanji, create additional items with different readings
        if (variations.length < 3 && content.onyomi) {
            const variation2 = { ...content };
            variation2.onyomi = variation2.onyomi + " (formal)";
            variations.push(variation2);
        }
    }

    return variations.slice(0, 3); // Limit to max 3 items
}

function fillFormWithAIContent(type, index, content) {
    console.log(`fillFormWithAIContent called with type=${type}, index=${index}, content=`, content);

    // Check if content is valid
    if (!content || typeof content !== 'object') {
        console.error(`Invalid content for ${type}:`, content);
        return;
    }

    let listSelector, namePrefix;
    if (type === 'grammar') {
        listSelector = '#grammarList';
        namePrefix = 'grammars';
    } else if (type === 'kanji') {
        listSelector = '#kanjiList';
        namePrefix = 'kanjis';
    } else if (type === 'vocabulary') {
        listSelector = '#vocabularyList';
        namePrefix = 'vocabularies';
    }

    const list = document.querySelector(listSelector);
    if (!list) {
        console.error(`List not found: ${listSelector}`);
        return;
    }

    const item = list.children[index];
    if (!item) {
        console.error(`Item not found at index ${index} in ${listSelector}`);
        return;
    }

    try {
        if (type === 'grammar') {
            const titleField = item.querySelector(`input[name="${namePrefix}[${index}].title"]`);
            const structureField = item.querySelector(`textarea[name="${namePrefix}[${index}].structure"]`);
            const meaningField = item.querySelector(`input[name="${namePrefix}[${index}].meaning"]`);
            const usageField = item.querySelector(`textarea[name="${namePrefix}[${index}].usage"]`);
            const exampleField = item.querySelector(`textarea[name="${namePrefix}[${index}].example"]`);

            if (content.title) {
                titleField.value = titleField.value.trim() ? titleField.value + " / " + content.title : content.title;
            }
            if (content.structure) {
                structureField.value = structureField.value.trim() ? structureField.value + "\n\n" + content.structure : content.structure;
            }
            if (content.meaning) {
                meaningField.value = meaningField.value.trim() ? meaningField.value + " / " + content.meaning : content.meaning;
            }
            if (content.usage) {
                usageField.value = usageField.value.trim() ? usageField.value + "\n\n" + content.usage : content.usage;
            }
            if (content.example) {
                exampleField.value = exampleField.value.trim() ? exampleField.value + "\n\n" + content.example : content.example;
            }
        } else if (type === 'kanji') {
            const characterField = item.querySelector(`input[name="${namePrefix}[${index}].character"]`);
            const onyomiField = item.querySelector(`input[name="${namePrefix}[${index}].onyomi"]`);
            const kunyomiField = item.querySelector(`input[name="${namePrefix}[${index}].kunyomi"]`);
            const meaningField = item.querySelector(`input[name="${namePrefix}[${index}].meaning"]`);

            if (content.character) {
                characterField.value = characterField.value.trim() ? characterField.value + " / " + content.character : content.character;
            }
            if (content.onyomi) {
                onyomiField.value = onyomiField.value.trim() ? onyomiField.value + " / " + content.onyomi : content.onyomi;
            }
            if (content.kunyomi) {
                kunyomiField.value = kunyomiField.value.trim() ? kunyomiField.value + " / " + content.kunyomi : content.kunyomi;
            }
            if (content.meaning) {
                meaningField.value = meaningField.value.trim() ? meaningField.value + " / " + content.meaning : content.meaning;
            }
        } else if (type === 'vocabulary') {
            const wordField = item.querySelector(`input[name="${namePrefix}[${index}].word"]`);
            const meaningField = item.querySelector(`input[name="${namePrefix}[${index}].meaning"]`);
            const readingField = item.querySelector(`input[name="${namePrefix}[${index}].reading"]`);
            const exampleField = item.querySelector(`textarea[name="${namePrefix}[${index}].example"]`);

            if (content.word) {
                wordField.value = wordField.value.trim() ? wordField.value + " / " + content.word : content.word;
            }
            if (content.meaning) {
                meaningField.value = meaningField.value.trim() ? meaningField.value + " / " + content.meaning : content.meaning;
            }
            if (content.reading) {
                readingField.value = readingField.value.trim() ? readingField.value + " / " + content.reading : content.reading;
            }
            if (content.example) {
                exampleField.value = exampleField.value.trim() ? exampleField.value + "\n\n" + content.example : content.example;
            }
        }
    } catch (error) {
        console.error(`Error filling form for ${type}:`, error);
    }
}

// Quiz form is now on separate page, no need for inline form handlers