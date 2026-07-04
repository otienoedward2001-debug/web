let projects = [];
let selectedProject = null;

const projectsGrid = document.getElementById('projects-grid');
const addProjectBtn = document.getElementById('addProjectBtn');
const folderInput = document.getElementById('folderInput');
const projectStatus = document.getElementById('projectStatus');
const previewCard = document.getElementById('project-preview');
const previewVisual = previewCard?.querySelector('.project-preview-visual');
const previewTitle = previewCard?.querySelector('h3');
const previewDescription = previewCard?.querySelector('p');
const previewOpenBtn = document.getElementById('previewOpenBtn');
const previewRemoveBtn = document.getElementById('previewRemoveBtn');

function renderPreview() {
  if (!previewCard || !previewVisual || !previewTitle || !previewDescription || !previewOpenBtn || !previewRemoveBtn) {
    return;
  }

  if (!selectedProject) {
    previewVisual.innerHTML = '<div class="preview-placeholder">Select a project</div>';
    previewTitle.textContent = 'Select a project to inspect it';
    previewDescription.textContent = 'Choose an uploaded project to view its preview, open it, or remove it from your portfolio.';
    previewOpenBtn.href = '#';
    previewOpenBtn.style.display = 'none';
    previewRemoveBtn.style.display = 'none';
    return;
  }

  previewOpenBtn.href = selectedProject.demo;
  previewOpenBtn.style.display = 'inline-flex';
  previewRemoveBtn.style.display = selectedProject.removable ? 'inline-flex' : 'none';

  if (selectedProject.preview) {
    previewVisual.innerHTML = `<img src="${selectedProject.preview}" alt="${selectedProject.title} preview" />`;
  } else {
    previewVisual.innerHTML = `<div class="preview-placeholder">${selectedProject.title.slice(0, 2).toUpperCase()}</div>`;
  }

  previewTitle.textContent = selectedProject.title;
  previewDescription.textContent = selectedProject.description;
}

function renderProjects() {
  if (!projectsGrid) {
    return;
  }

  if (!projects.length) {
    projectsGrid.innerHTML = `
      <article class="project-card reveal">
        <h3>No folders yet</h3>
        <p>Add a folder from your computer and it will appear here as a standalone project folder.</p>
      </article>
    `;
    selectedProject = null;
    if (typeof renderPreview === 'function') {
      renderPreview();
    }
    return;
  }

  if (!selectedProject && projects[0]) {
    selectedProject = projects[0];
  }

  const uploadedOnly = projects.filter((project) => project.removable === true);
  const visibleProjects = uploadedOnly.length ? uploadedOnly : projects;

  projectsGrid.innerHTML = visibleProjects
    .map(
      (project) => `
        <article class="project-card reveal ${selectedProject?.name === project.name ? 'project-card-active' : ''}" data-project-name="${project.name}">
          <div class="project-thumb">
            ${project.preview ? `<img src="${project.preview}" alt="${project.title} thumbnail" />` : `<div class="preview-placeholder">${project.title.slice(0, 2).toUpperCase()}</div>`}
          </div>
          <h3>${project.title}</h3>
          <p>Folder • ${project.description}</p>
          <div class="project-meta">
            ${project.tags.map((tag) => `<span>${tag}</span>`).join('')}
          </div>
          <div class="project-links">
            <a href="${project.demo}">Open Folder</a>
            ${project.removable ? `<button class="remove-project-btn" type="button" data-project-name="${project.name}">Remove</button>` : ''}
          </div>
        </article>
      `,
    )
    .join('');

  if (typeof renderPreview === 'function') {
    renderPreview();
  }
}

async function loadProjectsFromServer() {
  try {
    const response = await fetch('/api/projects/list');
    if (!response.ok) {
      return;
    }
    const folders = await response.json();
    projects = folders.map((folder) => ({
      name: folder.name,
      title: folder.name.replace(/-/g, ' '),
      description: 'Uploaded project folder ready to view.',
      tags: ['Local Folder', 'Live'],
      repo: 'https://github.com/',
      demo: `projects/${folder.name}/`,
      preview: folder.preview || null,
      removable: true,
    }));
    if (!selectedProject && projects[0]) {
      selectedProject = projects[0];
    } else if (selectedProject) {
      const stillExists = projects.some((project) => project.name === selectedProject.name);
      if (!stillExists) {
        selectedProject = projects[0] || null;
      }
    }
    renderProjects();
  } catch (error) {
    console.error('Unable to load projects', error);
  }
}

if (projectsGrid) {
  loadProjectsFromServer();
}

const year = document.getElementById('year');
if (year) {
  year.textContent = new Date().getFullYear();
}

const navToggle = document.querySelector('.nav-toggle');
const siteNav = document.querySelector('.site-nav');

if (navToggle && siteNav) {
  navToggle.addEventListener('click', () => {
    const isOpen = siteNav.classList.toggle('open');
    navToggle.setAttribute('aria-expanded', String(isOpen));
  });

  siteNav.querySelectorAll('a').forEach((link) => {
    link.addEventListener('click', () => {
      siteNav.classList.remove('open');
      navToggle.setAttribute('aria-expanded', 'false');
    });
  });
}

const observer = new IntersectionObserver(
  (entries) => {
    entries.forEach((entry) => {
      if (entry.isIntersecting) {
        entry.target.classList.add('visible');
        observer.unobserve(entry.target);
      }
    });
  },
  { threshold: 0.16 },
);

document.querySelectorAll('.reveal').forEach((item) => observer.observe(item));

const contactForm = document.getElementById('contactForm');
const formStatus = document.getElementById('formStatus');

if (contactForm && formStatus) {
  contactForm.addEventListener('submit', (event) => {
    event.preventDefault();

    const formData = new FormData(contactForm);
    const name = formData.get('name')?.toString().trim() || 'there';
    const email = formData.get('email')?.toString().trim() || '';
    const message = formData.get('message')?.toString().trim() || '';

    const subject = encodeURIComponent(`Portfolio inquiry from ${name}`);
    const body = encodeURIComponent(`Name: ${name}\nEmail: ${email}\n\nMessage:\n${message}`);

    window.location.href = `mailto:your@email.com?subject=${subject}&body=${body}`;
    formStatus.textContent = 'Opening your email app with your message...';
    contactForm.reset();
  });
}

function sanitizeName(name) {
  return String(name)
    .trim()
    .toLowerCase()
    .replace(/[^a-z0-9]+/g, '-')
    .replace(/^-+|-+$/g, '') || 'project';
}

async function readFileAsBase64(file) {
  return new Promise((resolve, reject) => {
    const reader = new FileReader();
    reader.onload = () => {
      const result = reader.result;
      if (typeof result === 'string' && result.startsWith('data:')) {
        resolve(result.split(',')[1]);
      } else {
        reject(new Error('Unable to read file data'));
      }
    };
    reader.onerror = () => reject(reader.error || new Error('Unable to read file'));
    reader.readAsDataURL(file);
  });
}

async function uploadSelectedFolder(files, folderName) {
  const uploadFiles = files
    .map((file) => {
      const relativePath = file.webkitRelativePath || file.name;
      const pathParts = relativePath.split('/');
      const cleanPath = pathParts.slice(1).join('/');
      return { path: cleanPath, file };
    })
    .filter((entry) => entry.path);

  if (!uploadFiles.length) {
    throw new Error('No files were selected');
  }

  const payload = {
    folderName,
    files: await Promise.all(
      uploadFiles.map(async (entry) => ({
        path: entry.path,
        content: await readFileAsBase64(entry.file),
      })),
    ),
  };

  const response = await fetch('/api/projects/upload', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload),
  });

  if (!response.ok) {
    throw new Error('Upload failed');
  }

  return response.json();
}

async function handleFolderSelection() {
  if (!folderInput?.files?.length) {
    return;
  }

  const selectedFiles = Array.from(folderInput.files);
  const folderName = sanitizeName(selectedFiles[0]?.webkitRelativePath?.split('/')[0] || 'project');

  if (projectStatus) {
    projectStatus.textContent = 'Uploading your project folder...';
  }

  try {
    const result = await uploadSelectedFolder(selectedFiles, folderName);
    await loadProjectsFromServer();
    if (projectStatus) {
      projectStatus.textContent = `Added ${result.folderName} with ${result.count} file${result.count === 1 ? '' : 's'}.`;
    }
  } catch (error) {
    if (projectStatus) {
      projectStatus.textContent = 'Could not add that folder. Please try again.';
    }
  } finally {
    folderInput.value = '';
  }
}

if (addProjectBtn) {
  addProjectBtn.addEventListener('click', async () => {
    if (window.showDirectoryPicker) {
      try {
        const handle = await window.showDirectoryPicker();
        const files = [];
        const stack = [handle];

        while (stack.length) {
          const current = stack.pop();
          if (current.kind === 'file') {
            files.push(current);
            continue;
          }
          for (const entry of current.values()) {
            stack.push(entry);
          }
        }

        const uploadFiles = [];
        for (const fileHandle of files) {
          const file = await fileHandle.getFile();
          uploadFiles.push(file);
        }

        const folderName = sanitizeName(handle.name || 'project');
        if (projectStatus) {
          projectStatus.textContent = 'Uploading your project folder...';
        }

        const result = await uploadSelectedFolder(
          uploadFiles.map((file) => ({
            name: file.name,
            webkitRelativePath: `${folderName}/${file.name}`,
            file,
          })),
          folderName,
        );

        await loadProjectsFromServer();
        if (projectStatus) {
          projectStatus.textContent = `Added ${result.folderName} with ${result.count} file${result.count === 1 ? '' : 's'}.`;
        }
      } catch (error) {
        if (projectStatus) {
          projectStatus.textContent = 'Folder selection was cancelled or unavailable.';
        }
      }
      return;
    }

    folderInput?.click();
  });
}

if (folderInput) {
  folderInput.addEventListener('change', handleFolderSelection);
}

projectsGrid?.addEventListener('click', (event) => {
  const removeButton = event.target.closest('.remove-project-btn');
  if (removeButton) {
    event.preventDefault();
    const projectName = removeButton.dataset.projectName;
    if (projectName) {
      fetch('/api/projects/delete', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ folderName: projectName }),
      })
        .then((response) => response.ok ? loadProjectsFromServer() : Promise.reject(new Error('Delete failed')))
        .then(() => {
          if (projectStatus) {
            projectStatus.textContent = `Removed ${projectName}.`;
          }
        })
        .catch(() => {
          if (projectStatus) {
            projectStatus.textContent = 'Could not remove that project.';
          }
        });
    }
    return;
  }

  const card = event.target.closest('.project-card');
  if (!card) {
    return;
  }

  const projectName = card.dataset.projectName;
  const project = projects.find((entry) => entry.name === projectName);
  if (project) {
    selectedProject = project;
    renderProjects();
  }
});

previewRemoveBtn?.addEventListener('click', () => {
  if (!selectedProject?.removable) {
    return;
  }

  fetch('/api/projects/delete', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ folderName: selectedProject.name }),
  })
    .then((response) => response.ok ? loadProjectsFromServer() : Promise.reject(new Error('Delete failed')))
    .then(() => {
      if (projectStatus) {
        projectStatus.textContent = `Removed ${selectedProject.name}.`;
      }
    })
    .catch(() => {
      if (projectStatus) {
        projectStatus.textContent = 'Could not remove that project.';
      }
    });
});
