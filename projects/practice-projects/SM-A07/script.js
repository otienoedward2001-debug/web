let projects = [
  {
    title: 'Smart Task Dashboard',
    description: 'A sleek productivity hub for tracking projects, deadlines, and priorities in real time.',
    tags: ['JavaScript', 'UI Design', 'Productivity'],
    repo: 'https://github.com/',
    demo: 'projects/demo-project/',
  },
  {
    title: 'AI Content Studio',
    description: 'A polished landing experience for showcasing AI-powered tools with a premium visual feel.',
    tags: ['HTML', 'CSS', 'Animation'],
    repo: 'https://github.com/',
    demo: 'projects/demo-project/',
  },
  {
    title: 'E-Commerce Experience',
    description: 'A modern shopfront featuring rich visuals, fluid interactions, and clean conversion flows.',
    tags: ['Java', 'Frontend', 'UX'],
    repo: 'https://github.com/',
    demo: 'projects/demo-project/',
  },
];

const projectsGrid = document.getElementById('projects-grid');
const addProjectBtn = document.getElementById('addProjectBtn');
const folderInput = document.getElementById('folderInput');
const projectStatus = document.getElementById('projectStatus');

function renderProjects() {
  if (!projectsGrid) {
    return;
  }

  projectsGrid.innerHTML = projects
    .map(
      (project) => `
        <article class="project-card reveal">
          <h3>${project.title}</h3>
          <p>${project.description}</p>
          <div class="project-meta">
            ${project.tags.map((tag) => `<span>${tag}</span>`).join('')}
          </div>
          <div class="project-links">
            <a href="${project.demo}">Open Folder</a>
            <a href="${project.repo}" target="_blank" rel="noreferrer">GitHub</a>
          </div>
        </article>
      `,
    )
    .join('');
}

if (projectsGrid) {
  renderProjects();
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
    projects.unshift({
      title: result.folderName.replace(/-/g, ' '),
      description: 'Added from your local folder selection.',
      tags: ['Local Folder', 'Uploaded'],
      repo: 'https://github.com/',
      demo: `projects/${result.folderName}/`,
    });
    renderProjects();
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

        projects.unshift({
          title: result.folderName.replace(/-/g, ' '),
          description: 'Added from your local folder selection.',
          tags: ['Local Folder', 'Uploaded'],
          repo: 'https://github.com/',
          demo: `projects/${result.folderName}/`,
        });
        renderProjects();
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
