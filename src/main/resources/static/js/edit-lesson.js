/**
 * edit-lesson.js
 * JS cho trang edit-lesson.html
 */

let csrfToken = "";
let csrfParameterName = "";
let courseId = null;
let lessonId = null;

/* ============================================================
   CREATE FORM GROUP
============================================================ */
function createFormGroup(labelText, inputType, name, value = "", rows = null) {
    const group = document.createElement("div");
    group.className = "form-group";

    const label = document.createElement("label");
    label.className = "form-label";
    label.textContent = labelText;
    group.appendChild(label);

    let input;
    if (inputType === "textarea") {
        input = document.createElement("textarea");
        if (rows) input.rows = rows;
        input.className = "form-textarea";
    } else {
        input = document.createElement("input");
        input.type = inputType;
        input.className = "form-input";
    }

    input.name = name;
    input.value = value || "";

    group.appendChild(input);
    return group;
}

/* ============================================================
   DYNAMIC ITEM GENERATOR
============================================================ */
function createGrammarItem(index, g = {}) {
    const item = document.createElement("div");
    item.className = "dynamic-item";

    item.appendChild(createFormGroup("Title", "text", `grammars[${index}].title`, g.title));
    item.appendChild(createFormGroup("Structure", "textarea", `grammars[${index}].structure`, g.structure, 3));
    item.appendChild(createFormGroup("Meaning", "text", `grammars[${index}].meaning`, g.meaning));
    item.appendChild(createFormGroup("Usage", "textarea", `grammars[${index}].usage`, g.usage, 3));
    item.appendChild(createFormGroup("Example", "textarea", `grammars[${index}].example`, g.example, 3));

    // AI button
    const aiBtn = document.createElement("button");
    aiBtn.type = "button";
    aiBtn.className = "btn btn-secondary";
    aiBtn.textContent = "🤖 AI";
    aiBtn.style.marginRight = "0.5rem";
    aiBtn.onclick = () => openAIModal('grammar', index);
    item.appendChild(aiBtn);

    const remove = document.createElement("button");
    remove.type = "button";
    remove.className = "btn btn-remove-item";
    remove.textContent = "Remove";
    remove.onclick = () => item.remove();
    item.appendChild(remove);

    return item;
}

function createKanjiItem(index, k = {}) {
    const item = document.createElement("div");
    item.className = "dynamic-item";

    item.appendChild(createFormGroup("Character", "text", `kanjis[${index}].character`, k.character));
    item.appendChild(createFormGroup("Onyomi", "text", `kanjis[${index}].onyomi`, k.onyomi));
    item.appendChild(createFormGroup("Kunyomi", "text", `kanjis[${index}].kunyomi`, k.kunyomi));
    item.appendChild(createFormGroup("Meaning", "text", `kanjis[${index}].meaning`, k.meaning));

    // AI button
    const aiBtn = document.createElement("button");
    aiBtn.type = "button";
    aiBtn.className = "btn btn-secondary";
    aiBtn.textContent = "🤖 AI";
    aiBtn.style.marginRight = "0.5rem";
    aiBtn.onclick = () => openAIModal('kanji', index);
    item.appendChild(aiBtn);

    const remove = document.createElement("button");
    remove.type = "button";
    remove.className = "btn btn-remove-item";
    remove.textContent = "Remove";
    remove.onclick = () => item.remove();
    item.appendChild(remove);

    return item;
}

function createVocabularyItem(index, v = {}) {
    const item = document.createElement("div");
    item.className = "dynamic-item";

    item.appendChild(createFormGroup("Word", "text", `vocabularies[${index}].word`, v.word));
    item.appendChild(createFormGroup("Meaning", "text", `vocabularies[${index}].meaning`, v.meaning));
    item.appendChild(createFormGroup("Reading", "text", `vocabularies[${index}].reading`, v.reading));
    item.appendChild(createFormGroup("Example", "textarea", `vocabularies[${index}].example`, v.example, 3));

    // AI button
    const aiBtn = document.createElement("button");
    aiBtn.type = "button";
    aiBtn.className = "btn btn-secondary";
    aiBtn.textContent = "🤖 AI";
    aiBtn.style.marginRight = "0.5rem";
    aiBtn.onclick = () => openAIModal('vocabulary', index);
    item.appendChild(aiBtn);

    const remove = document.createElement("button");
    remove.type = "button";
    remove.className = "btn btn-remove-item";
    remove.textContent = "Remove";
    remove.onclick = () => item.remove();
    item.appendChild(remove);

    return item;
}

/* ============================================================
   ADD ITEM
============================================================ */
function addGrammarItem(selector = "#editGrammarList") {
    const list = document.querySelector(selector);
    const index = list.querySelectorAll(".dynamic-item").length;
    list.appendChild(createGrammarItem(index));
}

function addKanjiItem(selector = "#editKanjiList") {
    const list = document.querySelector(selector);
    const index = list.querySelectorAll(".dynamic-item").length;
    list.appendChild(createKanjiItem(index));
}

function addVocabularyItem(selector = "#editVocabularyList") {
    const list = document.querySelector(selector);
    const index = list.querySelectorAll(".dynamic-item").length;
    list.appendChild(createVocabularyItem(index));
}

/* ============================================================
   SHOW ALERT
============================================================ */
function showAlert(message, type = "success") {
    document.querySelectorAll(".alert").forEach(a => a.remove());

    const alert = document.createElement("div");
    alert.className = `alert alert-${type}`;
    alert.textContent = message;

    const header = document.querySelector(".form-header");
    header.after(alert);

    setTimeout(() => {
        alert.style.opacity = "0";
        setTimeout(() => alert.remove(), 300);
    }, 2000);
}

/* ============================================================
   LOAD LESSON DATA
============================================================ */
async function loadLesson() {
    const res = await fetch(`/courses/${courseId}/lessons/${lessonId}/edit-data`);
    const lesson = await res.json();

    if (!lesson) return;

    document.querySelector("input[name='title']").value = lesson.title || "";
    document.querySelector("textarea[name='description']").value = lesson.description || "";
    document.querySelector("input[name='videoUrl']").value = lesson.videoUrl || "";

    /* LOAD GRAMMAR */
    const gList = document.getElementById("editGrammarList");
    gList.innerHTML = "";
    (lesson.grammars || []).forEach((g, i) => gList.appendChild(createGrammarItem(i, g)));

    /* LOAD KANJI */
    const kList = document.getElementById("editKanjiList");
    kList.innerHTML = "";
    (lesson.kanjis || []).forEach((k, i) => kList.appendChild(createKanjiItem(i, k)));

    /* LOAD VOCAB */
    const vList = document.getElementById("editVocabularyList");
    vList.innerHTML = "";
    (lesson.vocabularies || []).forEach((v, i) => vList.appendChild(createVocabularyItem(i, v)));
}

/* ============================================================
   SAVE LESSON
============================================================ */
async function saveLesson(goToQuiz = false) {
    const form = document.getElementById("lessonEditorForm");
    const formData = new FormData(form);

    const res = await fetch(`/courses/${courseId}/lessons/${lessonId}/update-ajax`, {
        method: "POST",
        body: formData
    });

    const result = await res.json();
    if (!result.success) {
        showAlert(result.message || "Update failed", "error");
        return;
    }

    showAlert("Lesson updated successfully!", "success");
    
    // Quiz creation is now only available in manage-lessons page
    // Removed redirect to quiz/create
}

/* ============================================================
   DELETE POPUP
============================================================ */
function initDeletePopup() {
    const popup = document.getElementById("deleteConfirmPopup");
    const deleteBtn = document.getElementById("deleteLessonBtn");
    const cancelBtn = document.getElementById("cancelDeleteBtn");
    const confirmBtn = document.getElementById("confirmDeleteBtn");

    deleteBtn.addEventListener("click", () => {
        popup.classList.remove("hidden");
        popup.style.display = "flex";
    });

    cancelBtn.addEventListener("click", () => {
        popup.style.display = "none";
        popup.classList.add("hidden");
    });

    confirmBtn.addEventListener("click", async () => {
        const res = await fetch(`/courses/${courseId}/lessons/${lessonId}/delete`, {
            method: "DELETE",
            headers: { "X-CSRF-TOKEN": csrfToken }
        });

        const result = await res.json();
        if (result.success) {
            window.location.href = `/courses/${courseId}/manage-lessons?success=Lesson deleted`;
        } else {
            showAlert(result.message || "Delete failed", "error");
        }
    });
}

/* ============================================================
   INIT
============================================================ */
/* ============================================================
   AI MODAL FUNCTIONS
============================================================ */
function openAIModal(type, index) {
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

function createAIModal() {
    const modal = document.createElement('div');
    modal.id = 'aiModal';
    modal.className = 'popup-overlay hidden';

    modal.innerHTML = `
        <div class="popup-box" style="width: 500px; max-width: 90vw;">
            <h3 class="popup-title" style="color: #ff7da8; margin-bottom: 1rem;">🤖 AI Content Generator</h3>

            <div class="form-group" style="margin-bottom: 1rem;">
                <label class="form-label" style="color: #ff7da8;">Level (Optional)</label>
                <select id="aiLevel" class="form-input" style="width: 100%;">
                    <option value="">All Levels</option>
                    <option value="N5">N5</option>
                    <option value="N4">N4</option>
                    <option value="N3">N3</option>
                    <option value="N2">N2</option>
                    <option value="N1">N1</option>
                </select>
            </div>

            <div class="form-group" style="margin-bottom: 1rem;">
                <label class="form-label" style="color: #ff7da8;">Japanese Text</label>
                <textarea
                    id="aiInputText"
                    class="form-textarea"
                    rows="4"
                    placeholder="Enter Japanese text to generate grammar, kanji, or vocabulary content..."
                    style="width: 100%; resize: vertical;"
                ></textarea>
            </div>

            <div class="popup-actions" style="justify-content: flex-end; gap: 0.75rem;">
                <button id="aiCancelBtn" class="btn btn-secondary">Cancel</button>
                <button id="aiGenerateBtn" class="btn btn-primary">Generate</button>
            </div>
        </div>
    `;

    // Add event listeners
    modal.querySelector('#aiCancelBtn').onclick = () => closeAIModal();
    modal.querySelector('#aiGenerateBtn').onclick = () => generateAIContent();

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
    }
}

async function generateAIContent() {
    const modal = document.getElementById('aiModal');
    const type = modal.dataset.type;
    const index = modal.dataset.index;
    const text = modal.querySelector('#aiInputText').value.trim();
    const level = modal.querySelector('#aiLevel').value;

    if (!text) {
        showAlert('Please enter some Japanese text', 'error');
        return;
    }

    // ✅ Kiểm tra premium trước khi gọi API
    const isPremium = window.isPremium !== undefined ? window.isPremium : false;
    const showUpgrade = window.showUpgrade !== undefined ? window.showUpgrade : true;
    
    if (!isPremium || showUpgrade) {
        // Hiển thị popup premium upgrade
        if (window.PremiumPopup && window.PremiumPopup.show) {
            window.PremiumPopup.show();
        } else {
            const popup = document.getElementById('premiumUpgradePopup');
            if (popup) {
                popup.style.display = 'flex';
            } else {
                showAlert('Premium subscription required for AI lesson generation feature. Please upgrade to premium to use this feature.', 'error');
            }
        }
        closeAIModal();
        return;
    }

    // Show loading
    const generateBtn = modal.querySelector('#aiGenerateBtn');
    const originalText = generateBtn.textContent;
    generateBtn.textContent = 'Generating...';
    generateBtn.disabled = true;

    try {
        // Call AI API
        const response = await fetch('/api/ai/generate-content', {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json',
                'X-CSRF-TOKEN': csrfToken
            },
            body: JSON.stringify({
                text: text,
                type: type,
                level: level || 'all'
            })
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
                    showAlert(data.error || 'Premium subscription required for AI lesson generation feature. Please upgrade to premium to use this feature.', 'error');
                }
            }
            return;
        }

        if (data.success) {
            // Fill form with generated content
            fillFormWithAIContent(type, index, data.content);
            closeAIModal();
            showAlert('Content generated successfully!', 'success');
        } else {
            throw new Error(data.error || 'Failed to generate content');
        }

    } catch (error) {
        console.error('AI generation error:', error);
        showAlert(error.message || 'Failed to generate content', 'error');
    } finally {
        generateBtn.textContent = originalText;
        generateBtn.disabled = false;
    }
}

function fillFormWithAIContent(type, index, content) {
    if (type === 'grammar') {
        const item = document.querySelector(`input[name="grammars[${index}].title"]`).closest('.dynamic-item');
        if (content.title) item.querySelector(`input[name="grammars[${index}].title"]`).value = content.title;
        if (content.structure) item.querySelector(`textarea[name="grammars[${index}].structure"]`).value = content.structure;
        if (content.meaning) item.querySelector(`input[name="grammars[${index}].meaning"]`).value = content.meaning;
        if (content.usage) item.querySelector(`textarea[name="grammars[${index}].usage"]`).value = content.usage;
        if (content.example) item.querySelector(`textarea[name="grammars[${index}].example"]`).value = content.example;
    } else if (type === 'kanji') {
        const item = document.querySelector(`input[name="kanjis[${index}].character"]`).closest('.dynamic-item');
        if (content.character) item.querySelector(`input[name="kanjis[${index}].character"]`).value = content.character;
        if (content.onyomi) item.querySelector(`input[name="kanjis[${index}].onyomi"]`).value = content.onyomi;
        if (content.kunyomi) item.querySelector(`input[name="kanjis[${index}].kunyomi"]`).value = content.kunyomi;
        if (content.meaning) item.querySelector(`input[name="kanjis[${index}].meaning"]`).value = content.meaning;
    } else if (type === 'vocabulary') {
        const item = document.querySelector(`input[name="vocabularies[${index}].word"]`).closest('.dynamic-item');
        if (content.word) item.querySelector(`input[name="vocabularies[${index}].word"]`).value = content.word;
        if (content.meaning) item.querySelector(`input[name="vocabularies[${index}].meaning"]`).value = content.meaning;
        if (content.reading) item.querySelector(`input[name="vocabularies[${index}].reading"]`).value = content.reading;
        if (content.example) item.querySelector(`textarea[name="vocabularies[${index}].example"]`).value = content.example;
    }
}

/* ============================================================
   INIT
============================================================ */
document.addEventListener("DOMContentLoaded", () => {

    const main = document.querySelector("main");
    courseId = main.dataset.courseId;
    lessonId = main.dataset.lessonId;

    const csrfInput = document.querySelector("input[name='_csrf']");
    if (csrfInput) csrfToken = csrfInput.value;

    loadLesson();
    initDeletePopup();

    document.getElementById("saveLessonBtn").onclick = () => saveLesson(false);
    // Removed: Save & Create Quiz button - quiz creation is now only in manage-lessons page
});
