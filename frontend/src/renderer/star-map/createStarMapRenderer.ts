import * as THREE from 'three'

import type { SystemNode, TransitLink } from '../../api/universe-types'
import { skyTexturePath, starSecuritySpritePath } from '../../assets/manifest/art-manifest'

export interface StarMapSelection {
  systemId: string | null
}

export interface StarMapRenderer {
  setData: (systems: SystemNode[], links: TransitLink[], selectedSystemId: string | null) => void
  resize: (width: number, height: number) => void
  dispose: () => void
}

/**
 * Three.js 星图渲染器：只消费稳定 ID 与坐标，不保存领域权威状态。
 * 若 public/assets 下存在安保恒星精灵则优先用 Sprite，否则回退球体。
 */
export function createStarMapRenderer(
  canvas: HTMLCanvasElement,
  onSelect: (selection: StarMapSelection) => void,
): StarMapRenderer {
  const renderer = new THREE.WebGLRenderer({ canvas, antialias: true, alpha: true })
  renderer.setPixelRatio(Math.min(window.devicePixelRatio || 1, 2))
  renderer.setClearColor(0x070b14, 1)

  const scene = new THREE.Scene()
  const camera = new THREE.PerspectiveCamera(55, 1, 0.1, 500)
  camera.position.set(0, -70, 55)
  camera.lookAt(0, 0, 0)

  const systemsGroup = new THREE.Group()
  const linksGroup = new THREE.Group()
  scene.add(linksGroup)
  scene.add(systemsGroup)

  const textureLoader = new THREE.TextureLoader()
  const spriteCache = new Map<string, THREE.Texture | null>()
  let skyMesh: THREE.Mesh | null = null
  const raycaster = new THREE.Raycaster()
  const pointer = new THREE.Vector2()
  let systemMeshes: THREE.Object3D[] = []
  let animationId = 0
  let disposed = false

  const pan = { x: 0, y: 0 }
  let scale = 1
  let dragging = false
  let lastX = 0
  let lastY = 0

  function colorForSecurity(security: number): number {
    if (security >= 0.8) return 0x3db8a0
    if (security >= 0.5) return 0x7f92a6
    if (security >= 0.1) return 0xc8922a
    return 0xb85a5a
  }

  function loadSpriteTexture(url: string): Promise<THREE.Texture | null> {
    if (spriteCache.has(url)) {
      return Promise.resolve(spriteCache.get(url) ?? null)
    }
    return new Promise((resolve) => {
      textureLoader.load(
        url,
        (texture) => {
          spriteCache.set(url, texture)
          resolve(texture)
        },
        undefined,
        () => {
          spriteCache.set(url, null)
          resolve(null)
        },
      )
    })
  }

  void loadSpriteTexture(skyTexturePath('void')).then((texture) => {
    if (!texture || disposed || skyMesh) {
      return
    }
    texture.colorSpace = THREE.SRGBColorSpace
    const geometry = new THREE.SphereGeometry(200, 32, 16)
    const material = new THREE.MeshBasicMaterial({
      map: texture,
      side: THREE.BackSide,
      depthWrite: false,
    })
    skyMesh = new THREE.Mesh(geometry, material)
    scene.add(skyMesh)
  })

  async function setData(
    systems: SystemNode[],
    links: TransitLink[],
    selectedSystemId: string | null,
  ): Promise<void> {
    while (systemsGroup.children.length > 0) {
      const child = systemsGroup.children.pop()
      child?.removeFromParent()
    }
    while (linksGroup.children.length > 0) {
      const child = linksGroup.children.pop()
      child?.removeFromParent()
    }
    systemMeshes = []

    const byId = new Map(systems.map((system) => [system.systemId, system]))
    for (const link of links) {
      const from = byId.get(link.fromSystemId)
      const to = byId.get(link.toSystemId)
      if (!from || !to) {
        continue
      }
      const geometry = new THREE.BufferGeometry().setFromPoints([
        new THREE.Vector3(from.x, from.y, from.z * 0.35),
        new THREE.Vector3(to.x, to.y, to.z * 0.35),
      ])
      const material = new THREE.LineBasicMaterial({
        color: link.linkType === 'RIFT' ? 0xc8922a : 0x3db8a0,
        transparent: true,
        opacity: 0.45,
      })
      linksGroup.add(new THREE.Line(geometry, material))
    }

    for (const system of systems) {
      const selected = system.systemId === selectedSystemId
      const spriteUrl = starSecuritySpritePath(system.security)
      const texture = await loadSpriteTexture(spriteUrl)
      let object: THREE.Object3D
      if (texture) {
        const material = new THREE.SpriteMaterial({
          map: texture,
          transparent: true,
          depthWrite: false,
        })
        const sprite = new THREE.Sprite(material)
        const size = selected ? 2.4 : 1.6
        sprite.scale.set(size, size, 1)
        object = sprite
      } else {
        const radius = selected ? 1.35 : 0.85
        const geometry = new THREE.SphereGeometry(radius, 12, 12)
        const material = new THREE.MeshBasicMaterial({ color: colorForSecurity(system.security) })
        object = new THREE.Mesh(geometry, material)
      }
      object.position.set(system.x, system.y, system.z * 0.35)
      object.userData.systemId = system.systemId
      systemsGroup.add(object)
      systemMeshes.push(object)
    }
  }

  function resize(width: number, height: number): void {
    renderer.setSize(width, height, false)
    camera.aspect = width / Math.max(height, 1)
    camera.updateProjectionMatrix()
  }

  function renderFrame(): void {
    if (disposed) {
      return
    }
    camera.position.set(pan.x, pan.y - 70 / scale, 55 / scale)
    camera.lookAt(pan.x, pan.y, 0)
    renderer.render(scene, camera)
    animationId = window.requestAnimationFrame(renderFrame)
  }

  function onPointerDown(event: PointerEvent): void {
    dragging = true
    lastX = event.clientX
    lastY = event.clientY
  }

  function onPointerMove(event: PointerEvent): void {
    if (!dragging) {
      return
    }
    pan.x -= (event.clientX - lastX) * 0.08
    pan.y += (event.clientY - lastY) * 0.08
    lastX = event.clientX
    lastY = event.clientY
  }

  function onPointerUp(event: PointerEvent): void {
    const wasDrag = Math.abs(event.clientX - lastX) + Math.abs(event.clientY - lastY) > 4
    dragging = false
    if (wasDrag) {
      return
    }
    const rect = canvas.getBoundingClientRect()
    pointer.x = ((event.clientX - rect.left) / rect.width) * 2 - 1
    pointer.y = -((event.clientY - rect.top) / rect.height) * 2 + 1
    raycaster.setFromCamera(pointer, camera)
    const hits = raycaster.intersectObjects(systemMeshes, false)
    if (hits.length > 0) {
      onSelect({ systemId: String(hits[0].object.userData.systemId) })
    } else {
      onSelect({ systemId: null })
    }
  }

  function onWheel(event: WheelEvent): void {
    event.preventDefault()
    scale = Math.min(3, Math.max(0.45, scale * (event.deltaY > 0 ? 0.92 : 1.08)))
  }

  canvas.addEventListener('pointerdown', onPointerDown)
  canvas.addEventListener('pointermove', onPointerMove)
  canvas.addEventListener('pointerup', onPointerUp)
  canvas.addEventListener('wheel', onWheel, { passive: false })
  animationId = window.requestAnimationFrame(renderFrame)

  return {
    setData: (systems, links, selectedSystemId) => {
      void setData(systems, links, selectedSystemId)
    },
    resize,
    dispose() {
      disposed = true
      window.cancelAnimationFrame(animationId)
      canvas.removeEventListener('pointerdown', onPointerDown)
      canvas.removeEventListener('pointermove', onPointerMove)
      canvas.removeEventListener('pointerup', onPointerUp)
      canvas.removeEventListener('wheel', onWheel)
      for (const texture of spriteCache.values()) {
        texture?.dispose()
      }
      renderer.dispose()
    },
  }
}
